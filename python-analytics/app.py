from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
import pandas as pd
import numpy as np

app = FastAPI(title="InsightHub Analytics Engine")


class AnalyzeRequest(BaseModel):
    datasetPath: str
    config: dict = {}


def parse_date(series: pd.Series) -> pd.Series:
    return pd.to_datetime(series, errors="coerce", utc=True)


def records_from_group(df: pd.DataFrame, value_col: str):
    return [{"date": str(row["date"]), "value": float(row[value_col])} for _, row in df.iterrows()]


@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/analyze")
def analyze(req: AnalyzeRequest):
    config = req.config or {}
    items_path = config.get("itemsPath")

    try:
        orders = pd.read_csv(req.datasetPath)
    except Exception as exc:
        raise HTTPException(status_code=400, detail=f"Cannot read orders CSV: {exc}")

    required = {"order_id", "order_date", "total_amount", "status"}
    missing = required - set(orders.columns)
    if missing:
        raise HTTPException(status_code=400, detail=f"Missing required columns: {sorted(missing)}")

    orders["order_date"] = parse_date(orders["order_date"])
    orders = orders.dropna(subset=["order_date"]).copy()
    orders["total_amount"] = pd.to_numeric(orders["total_amount"], errors="coerce").fillna(0)
    orders["status"] = orders["status"].astype(str).str.lower()

    valid_orders = orders[~orders["status"].isin(["cancelled"])].copy()
    refunded_orders = orders[orders["status"] == "refunded"]

    revenue = float(valid_orders["total_amount"].sum())
    order_count = int(valid_orders["order_id"].nunique())
    aov = float(revenue / order_count) if order_count else 0.0
    refund_rate = float(refunded_orders["order_id"].nunique() / max(order_count, 1))

    repeat_customer_rate = 0.0
    if "customer_id" in valid_orders.columns:
        customer_counts = valid_orders.groupby("customer_id")["order_id"].nunique()
        if len(customer_counts) > 0:
            repeat_customer_rate = float((customer_counts > 1).sum() / len(customer_counts))

    daily = (
        valid_orders.assign(date=valid_orders["order_date"].dt.date)
        .groupby("date", as_index=False)
        .agg(daily_revenue=("total_amount", "sum"), daily_orders=("order_id", "nunique"))
        .sort_values("date")
    )

    weekly = (
        valid_orders.assign(week=valid_orders["order_date"].dt.to_period("W").astype(str))
        .groupby("week", as_index=False)
        .agg(revenue=("total_amount", "sum"), orders=("order_id", "nunique"))
        .sort_values("week")
    )

    channel_performance = []
    if "channel" in valid_orders.columns:
        channel = (
            valid_orders.groupby("channel", as_index=False)
            .agg(revenue=("total_amount", "sum"), orders=("order_id", "nunique"))
            .sort_values("revenue", ascending=False)
        )
        channel_performance = channel.to_dict(orient="records")

    mean_rev = daily["daily_revenue"].mean() if not daily.empty else 0
    std_rev = daily["daily_revenue"].std(ddof=0) if not daily.empty else 0
    anomalies = []
    if std_rev and not np.isnan(std_rev):
        for _, row in daily.iterrows():
            z = (row["daily_revenue"] - mean_rev) / std_rev
            if abs(z) >= 2:
                anomalies.append(
                    {
                        "date": str(row["date"]),
                        "type": "spike" if z > 0 else "drop",
                        "severity": float(abs(z)),
                        "note": f"Revenue {z:.1f}σ from mean",
                    }
                )

    top_products = []
    category_performance = []
    margin_summary = {}

    if items_path:
        try:
            items = pd.read_csv(items_path)
            item_required = {"order_id", "quantity", "unit_price"}
            item_missing = item_required - set(items.columns)
            if item_missing:
                raise HTTPException(status_code=400, detail=f"Missing item columns: {sorted(item_missing)}")

            items["quantity"] = pd.to_numeric(items["quantity"], errors="coerce").fillna(0)
            items["unit_price"] = pd.to_numeric(items["unit_price"], errors="coerce").fillna(0)
            items["item_revenue"] = items["quantity"] * items["unit_price"]

            product_col = "sku" if "sku" in items.columns else "product_name" if "product_name" in items.columns else None
            if product_col:
                products = (
                    items.groupby(product_col, as_index=False)
                    .agg(revenue=("item_revenue", "sum"), units=("quantity", "sum"))
                    .sort_values("revenue", ascending=False)
                    .head(10)
                )
                top_products = products.rename(columns={product_col: "product"}).to_dict(orient="records")

            if "category" in items.columns:
                categories = (
                    items.groupby("category", as_index=False)
                    .agg(revenue=("item_revenue", "sum"), units=("quantity", "sum"))
                    .sort_values("revenue", ascending=False)
                )
                category_performance = categories.to_dict(orient="records")

            if "cost" in items.columns:
                items["cost"] = pd.to_numeric(items["cost"], errors="coerce").fillna(0)
                items["item_cost"] = items["quantity"] * items["cost"]
                total_item_revenue = float(items["item_revenue"].sum())
                total_item_cost = float(items["item_cost"].sum())
                margin_summary = {
                    "revenue": total_item_revenue,
                    "cost": total_item_cost,
                    "gross_margin": total_item_revenue - total_item_cost,
                    "gross_margin_rate": (total_item_revenue - total_item_cost) / total_item_revenue if total_item_revenue else 0.0,
                }
        except HTTPException:
            raise
        except Exception as exc:
            raise HTTPException(status_code=400, detail=f"Cannot read items CSV: {exc}")

    response = {
        "kpis": {
            "revenue": revenue,
            "orders": order_count,
            "aov": aov,
            "refund_rate": refund_rate,
            "repeat_customer_rate": repeat_customer_rate,
        },
        "time_series": {
            "daily_revenue": records_from_group(daily.rename(columns={"date": "date"}), "daily_revenue"),
            "daily_orders": [
                {"date": str(row["date"]), "value": int(row["daily_orders"])} for _, row in daily.iterrows()
            ],
            "weekly_revenue": [{"week": row["week"], "value": float(row["revenue"])} for _, row in weekly.iterrows()],
            "weekly_orders": [{"week": row["week"], "value": int(row["orders"])} for _, row in weekly.iterrows()],
        },
        "channel_performance": channel_performance,
        "top_products": top_products,
        "category_performance": category_performance,
        "margin_summary": margin_summary,
        "anomalies": anomalies,
    }

    return response

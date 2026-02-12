# InsightHub Commerce (Java + Python + Ruby)

Hybrid V2 for e-commerce sales analytics:
- **Java (Spring Boot):** auth, uploads, jobs, persistence, orchestration.
- **Python (FastAPI):** KPI + trends + product/category/margin + anomalies.
- **Ruby (Sinatra):** HTML report rendering + simple schedule registry.

## Architecture

1. Upload Orders CSV to Java API (`/datasets`).
2. (Optional V2) Upload Order Items CSV to Java API (`/datasets`).
3. Create analysis job (`/jobs`) using orders dataset and optional items dataset.
4. Java calls Python `/analyze` and stores output in `analysis_results`.
5. Generate report (`/jobs/{id}/report`) via Ruby `/render`.
6. Download report (`/reports/{id}/download`).

## Quick start

```bash
docker compose up --build
```

Services:
- Java API: `http://localhost:8080`
- Python analytics: `http://localhost:8001`
- Ruby reports: `http://localhost:4567`

## Kaggle dataset helper

```python
import kagglehub
path = kagglehub.dataset_download("thedevastator/unlock-profits-with-e-commerce-sales-data")
print(path)
```

## API flow example (V2)

```bash
# 1) Register
curl -X POST http://localhost:8080/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"demo@insighthub.dev","password":"Passw0rd!"}'

# 2) Login
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"demo@insighthub.dev","password":"Passw0rd!"}' | jq -r .token)

# 3) Upload orders CSV
ORDERS_DATASET_ID=$(curl -s -X POST http://localhost:8080/datasets \
  -H "Authorization: Bearer $TOKEN" \
  -F "name=Orders" \
  -F "file=@orders.csv" | jq -r .id)

# 4) Upload items CSV (optional but recommended for V2)
ITEMS_DATASET_ID=$(curl -s -X POST http://localhost:8080/datasets \
  -H "Authorization: Bearer $TOKEN" \
  -F "name=OrderItems" \
  -F "file=@order_items.csv" | jq -r .id)

# 5) Create analysis job with items support
JOB_ID=$(curl -s -X POST http://localhost:8080/jobs \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d "{\"datasetId\":$ORDERS_DATASET_ID,\"itemsDatasetId\":$ITEMS_DATASET_ID}" | jq -r .id)

# 6) Fetch analytics result JSON
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/jobs/$JOB_ID/result

# 7) Generate HTML report
REPORT_ID=$(curl -s -X POST "http://localhost:8080/jobs/$JOB_ID/report?format=html" \
  -H "Authorization: Bearer $TOKEN" | jq -r .id)

# 8) Download report
curl -L -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/reports/$REPORT_ID/download" -o report.html

# 9) Optional schedule registration (Ruby service)
curl -X POST http://localhost:4567/schedule \
  -H 'Content-Type: application/json' \
  -d "{\"jobId\":$JOB_ID,\"email\":\"owner@shop.dev\",\"cadence\":\"weekly\"}"
```

## V2 analytics supported

- Revenue, orders, AOV
- Daily + weekly trend
- Refund rate
- Repeat customer rate (if `customer_id` exists)
- Channel performance (if `channel` exists)
- Top products (if items CSV includes `sku` or `product_name`)
- Category performance (if items CSV includes `category`)
- Margin summary (if items CSV includes `cost`)
- Anomaly detection (2σ daily spikes/drops)

## CSV requirements

### Orders CSV required
- `order_id`
- `order_date`
- `total_amount`
- `status`

Optional: `customer_id`, `channel`, `region`, `payment_method`

### Items CSV required for product analytics
- `order_id`
- `quantity`
- `unit_price`

Optional: `sku`, `product_name`, `category`, `cost`

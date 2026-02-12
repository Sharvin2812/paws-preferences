FROM ruby:3.3
WORKDIR /app
COPY Gemfile .
RUN bundle install
COPY app.rb ./
COPY views ./views
EXPOSE 4567
CMD ["ruby", "app.rb", "-o", "0.0.0.0", "-p", "4567"]

require 'sinatra'
require 'json'
require 'erb'
require 'fileutils'
require 'securerandom'

set :bind, '0.0.0.0'
set :port, 4567
SCHEDULES = []

get '/health' do
  content_type :json
  { status: 'ok' }.to_json
end

post '/render' do
  content_type :json
  payload = JSON.parse(request.body.read)

  title = payload['reportTitle'] || 'InsightHub Commerce Report'
  result = payload['resultJson']
  parsed = result.is_a?(String) ? JSON.parse(result) : result
  output_path = payload['outputPath'] || "./storage/reports/report-#{Time.now.to_i}.html"

  html = erb :commerce_v1, locals: { title: title, data: parsed }

  FileUtils.mkdir_p(File.dirname(output_path))
  File.write(output_path, html)

  { reportPath: File.expand_path(output_path), html: html }.to_json
rescue StandardError => e
  status 400
  { error: e.message }.to_json
end

post '/schedule' do
  content_type :json
  payload = JSON.parse(request.body.read)
  schedule = {
    id: SecureRandom.uuid,
    email: payload['email'],
    cadence: payload['cadence'] || 'weekly',
    jobId: payload['jobId'],
    createdAt: Time.now.utc
  }
  SCHEDULES << schedule
  schedule.to_json
rescue StandardError => e
  status 400
  { error: e.message }.to_json
end

get '/schedules' do
  content_type :json
  { schedules: SCHEDULES }.to_json
end

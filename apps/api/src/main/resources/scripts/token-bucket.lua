local key = KEYS[1]
local capacity = tonumber(ARGV[1])
local refill_rate = tonumber(ARGV[2])
local requested = tonumber(ARGV[3])
local ttl_ms = tonumber(ARGV[4])

local now_parts = redis.call('TIME')
local now_ms = tonumber(now_parts[1]) * 1000 + math.floor(tonumber(now_parts[2]) / 1000)

local data = redis.call('HMGET', key, 'tokens', 'ts')
local tokens = tonumber(data[1])
local last_ts = tonumber(data[2])

if tokens == nil or last_ts == nil then
  tokens = capacity
  last_ts = now_ms
else
  local delta = math.max(0, now_ms - last_ts)
  tokens = math.min(capacity, tokens + delta * refill_rate)
  last_ts = now_ms
end

local allowed = 0
if requested > 0 then
  if tokens >= requested then
    tokens = tokens - requested
    allowed = 1
  end
  redis.call('HSET', key, 'tokens', tostring(tokens), 'ts', tostring(last_ts))
  redis.call('PEXPIRE', key, ttl_ms)
end

local retry_after = 0
if tokens < 1.0 then
  local missing = 1.0 - tokens
  local ms_needed = math.ceil(missing / refill_rate)
  retry_after = math.max(1, math.floor((ms_needed + 999) / 1000))
end

return { allowed, math.floor(tokens), retry_after }

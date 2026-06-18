-- Reserve a product in a flash sale slot
-- @param KEYS[1] - flash sale slot id
-- @param KEYS[2] - flash sale slot limit
-- @param KEYS[3] - flash sale slot sold
-- @param KEYS[4] - flash sale slot quota
-- @param ARGV[1] - product id
-- @param ARGV[2] - user id
-- @param ARGV[3] - price
-- @param ARGV[4] - daily limit
-- @param ARGV[5] - quota expiration time
-- @return 1 if successful, -1 if product already reserved, -2 if limit reached, -3 if insufficient balance

local sold = tonumber(redis.call('HGET', KEYS[1], ARGV[1]) or '0')
local limit = tonumber(redis.call('HGET', KEYS[2], ARGV[1]) or '0')
if sold >= limit then return -2 end
local quota = tonumber(redis.call('GET', KEYS[4]) or '0')
local dailyLimit = tonumber(ARGV[4])
if quota >= dailyLimit then return -1 end
local balance = tonumber(redis.call('HGET', KEYS[3], ARGV[2]) or '0')
local price = tonumber(ARGV[3])
if balance < price then return -3 end
redis.call('HINCRBY', KEYS[1], ARGV[1], 1)
redis.call('HINCRBY', KEYS[3], ARGV[2], -price)
local newQuota = redis.call('INCR', KEYS[4])
if newQuota == 1 then
  redis.call('EXPIRE', KEYS[4], tonumber(ARGV[5]))
end
return 1

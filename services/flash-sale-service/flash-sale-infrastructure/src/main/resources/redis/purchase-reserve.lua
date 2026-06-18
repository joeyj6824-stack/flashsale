if redis.call('HEXISTS', KEYS[3], ARGV[2]) == 1 then return -1 end
local sold = tonumber(redis.call('HGET', KEYS[1], ARGV[1]) or '0')
local limit = tonumber(redis.call('HGET', KEYS[2], ARGV[1]) or '0')
if sold >= limit then return -2 end
local balance = tonumber(redis.call('HGET', KEYS[4], ARGV[2]) or '0')
local price = tonumber(ARGV[3])
if balance < price then return -3 end
redis.call('HINCRBY', KEYS[1], ARGV[1], 1)
redis.call('HINCRBY', KEYS[4], ARGV[2], -price)
redis.call('HSET', KEYS[3], ARGV[2], ARGV[1])
return 1

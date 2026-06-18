redis.call('HINCRBY', KEYS[1], ARGV[1], -1)
redis.call('HINCRBY', KEYS[2], ARGV[2], ARGV[3])
local quota = tonumber(redis.call('GET', KEYS[3]) or '0')
if quota > 0 then redis.call('DECR', KEYS[3]) end
return 1

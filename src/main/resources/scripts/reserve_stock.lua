-- KEYS[1] = inv:stock:{itemId}
-- KEYS[2] = hold:{holdId}
-- KEYS[3] = hold:shadow:{holdId}
-- ARGV[1] = quantity
-- ARGV[2] = hold JSON payload
-- ARGV[3] = hold TTL seconds (300)
-- ARGV[4] = shadow TTL seconds (310)

local stock = tonumber(redis.call('GET', KEYS[1]))
local qty = tonumber(ARGV[1])

if stock == nil then
    return -1
end

if stock < qty then
    return 0
end

redis.call('DECRBY', KEYS[1], qty)
redis.call('SET', KEYS[2], ARGV[2], 'EX', tonumber(ARGV[3]))
redis.call('SET', KEYS[3], ARGV[2], 'EX', tonumber(ARGV[4]))
return 1
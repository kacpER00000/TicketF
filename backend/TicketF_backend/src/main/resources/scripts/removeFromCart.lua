local cartKey = KEYS[1]
local eventSeatId = tonumber(ARGV[1])
local seatId = tostring(ARGV[2])
local price = tonumber(ARGV[3])
local eventId = tostring(ARGV[4])
local userId = tostring(ARGV[5])

local cartJson = redis.call('GET', cartKey)

if not cartJson or cartJson == "" then
    return redis.error_reply("Your cart is empty")
end

local cart = cjson.decode(cartJson)
if not cart.items then
    return redis.error_reply("Your cart is empty")
end

local lockKeyToDelete = "lock:event:" .. eventId .. ":seat:" .. seatId
local lockUserId = redis.call('GET', lockKeyToDelete)

if lockUserId and userId ~= lockUserId then
    return redis.error_reply("Error during unlocking seat: you are not the owner")
end

local itemFound = false
for index, item in ipairs(cart.items) do
    if tonumber(item.eventSeatId) == eventSeatId then
        table.remove(cart.items, index)
        cart.temporaryTotalAmount = math.max(0, math.floor((cart.temporaryTotalAmount - price) * 100 + 0.5) / 100)
        itemFound = true
        break
    end
end

if not itemFound then
    return redis.error_reply("Seat " .. seatId .. " is not in your cart")
end

redis.call('DEL', lockKeyToDelete)

if #cart.items == 0 then
    redis.call('DEL', cartKey)
else
    for _, item in ipairs(cart.items) do
        local lockKey = "lock:event:" .. tostring(eventId) .. ":seat:" .. tostring(item.seatId)
        local owner = redis.call("GET", lockKey)
        if owner == userId then
            redis.call("EXPIRE", lockKey, 300)
        end
    end
    local updatedCart = cjson.encode(cart)
    redis.call("SET", cartKey, updatedCart, "EX", 300)
end

return "OK"
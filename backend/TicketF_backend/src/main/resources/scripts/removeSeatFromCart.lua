local cartKey = KEYS[1]
local eventSeatId = tonumber(ARGV[1])
local seatId = tostring(ARGV[2])
local price = tonumber(ARGV[3])
local eventId = tostring(ARGV[4])
local userId = tostring(ARGV[5])

local function encodeCart(cart)
    local json = cjson.encode(cart)
    json = string.gsub(json, '"seatedItems":{}', '"seatedItems":[]')
    json = string.gsub(json, '"standingItems":{}', '"standingItems":[]')
    return json
end

local cartJson = redis.call('GET', cartKey)
if not cartJson or cartJson == "" then
    return redis.error_reply("Your cart is empty")
end

local cart = cjson.decode(cartJson)
if not cart.seatedItems then
    return redis.error_reply("Your cart is empty")
end
if cart.eventId and tostring(cart.eventId) ~= eventId then
    return redis.error_reply("Cannot remove seats from a different event than the one in your cart")
end

local lockKeyToDelete = "lock:event:" .. eventId .. ":seat:" .. seatId
local lockUserId = redis.call('GET', lockKeyToDelete)
if lockUserId and userId ~= lockUserId then
    return redis.error_reply("Error during unlocking seat: you are not the owner")
end

local itemFound = false
for index, item in ipairs(cart.seatedItems) do
    if tonumber(item.eventSeatId) == eventSeatId then
        table.remove(cart.seatedItems, index)
        cart.temporaryTotalAmount = math.max(0, math.floor((cart.temporaryTotalAmount - price) * 100 + 0.5) / 100)
        itemFound = true
        break
    end
end

if not itemFound then
    return redis.error_reply("Seat " .. seatId .. " is not in your cart")
end

redis.call('DEL', lockKeyToDelete)

local standingItems = cart.standingItems or {}
if #cart.seatedItems == 0 and #standingItems == 0 then
    redis.call('DEL', cartKey)
else
    for _, item in ipairs(cart.seatedItems) do
        local lockKey = "lock:event:" .. eventId .. ":seat:" .. tostring(item.seatId)
        local owner = redis.call('GET', lockKey)
        if owner == userId then
            redis.call('EXPIRE', lockKey, 300)
        end
    end
    redis.call('SET', cartKey, encodeCart(cart), 'EX', 300)
end

return "OK"
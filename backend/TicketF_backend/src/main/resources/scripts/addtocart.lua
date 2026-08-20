local cartKey = KEYS[1]
local newCartItemsJson = ARGV[1]
local newCartItems = cjson.decode(newCartItemsJson)
local totalAmount = tonumber(ARGV[2])
local eventId = tostring(ARGV[3])
local userId = tostring(ARGV[4])

if not newCartItems or #newCartItems == 0 then
    return redis.error_reply("No seats provided")
end

local cartJson = redis.call('GET', cartKey)
local cart
if cartJson and cartJson ~= "" then
    cart = cjson.decode(cartJson)
    if cart.eventId and tostring(cart.eventId) ~= eventId then
        return redis.error_reply("Cannot add seats from a different event to an existing cart")
    end
else
    cart = {
        ["@class"] = "org.ticketf_backend.redis.CartRedisModel",
        eventId = tonumber(eventId),
        items = {},
        temporaryTotalAmount = 0
    }
end

for _, item in ipairs(newCartItems) do
    local lockKey = "lock:event:" .. eventId .. ":seat:" .. tostring(item.seatId)
    local currentOwner = redis.call('GET', lockKey)
    if currentOwner and currentOwner ~= userId then
        return redis.error_reply("Seat " .. tostring(item.seatId) .. " is already locked by another user")
    end
end

for _, item in ipairs(newCartItems) do
    local lockKey = "lock:event:" .. eventId .. ":seat:" .. tostring(item.seatId)
    redis.call('SET', lockKey, userId, 'EX', 300)
    item["@class"] = "org.ticketf_backend.redis.CartItemRedisModel"
    table.insert(cart.items, item)
end

cart.temporaryTotalAmount = math.floor((cart.temporaryTotalAmount + totalAmount) * 100 + 0.5) / 100

local updatedCartJson = cjson.encode(cart)
redis.call('SET', cartKey, updatedCartJson, 'EX', 300)

return "OK"
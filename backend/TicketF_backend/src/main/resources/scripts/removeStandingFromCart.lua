local cartKey = KEYS[1]
local eventSectorId = tonumber(ARGV[1])
local unitPrice = tonumber(ARGV[2])
local eventId = tostring(ARGV[3])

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
if cart.eventId and tostring(cart.eventId) ~= eventId then
    return redis.error_reply("Cannot remove standing tickets from a different event than the one in your cart")
end

local remainingItems = {}
local removedQuantity = 0
for _, item in ipairs(cart.standingItems or {}) do
    if tonumber(item.eventSectorId) == eventSectorId then
        removedQuantity = removedQuantity + tonumber(item.quantity)
    else
        table.insert(remainingItems, item)
    end
end

if removedQuantity == 0 then
    return redis.error_reply("Sector " .. tostring(eventSectorId) .. " is not in your cart")
end

local availableTicketsKey = "event:" .. eventId .. ":eventSectorId:" .. tostring(eventSectorId) .. ":availableTickets"
if redis.call('EXISTS', availableTicketsKey) == 0 then
    return redis.error_reply("Available tickets count not initialized in Redis for sector " .. tostring(eventSectorId))
end

local newAvailable = redis.call('INCRBY', availableTicketsKey, removedQuantity)

cart.standingItems = remainingItems
cart.temporaryTotalAmount = math.max(0, math.floor((cart.temporaryTotalAmount - unitPrice * removedQuantity) * 100 + 0.5) / 100)

local seatedItems = cart.seatedItems or {}
if #seatedItems == 0 and #remainingItems == 0 then
    redis.call('DEL', cartKey)
else
    redis.call('SET', cartKey, encodeCart(cart), 'EX', 300)
end

return tostring(newAvailable)

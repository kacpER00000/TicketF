local cartKey = KEYS[1]
local newCartSeatedItemsJson = ARGV[1]
local newCartSeatedItems = cjson.decode(newCartSeatedItemsJson)
local newCartStandingItemsJson = ARGV[2]
local newCartStandingItems = cjson.decode(newCartStandingItemsJson)
local totalAmount = tonumber(ARGV[3])
local eventId = tostring(ARGV[4])
local userId = tostring(ARGV[5])

local function encodeCart(cartToEncode)
    local json = cjson.encode(cartToEncode)
    -- cjson serializes empty tables as objects, but CartRedisModel expects arrays
    json = string.gsub(json, '"seatedItems":{}', '"seatedItems":[]')
    json = string.gsub(json, '"standingItems":{}', '"standingItems":[]')
    return json
end

if #newCartSeatedItems == 0 and #newCartStandingItems == 0 then
    return redis.error_reply("No data to cart provided")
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
        seatedItems = {},
        standingItems = {},
        temporaryTotalAmount = 0
    }
end

for _, item in ipairs(newCartSeatedItems) do
    local lockKey = "lock:event:" .. eventId .. ":seat:" .. tostring(item.eventSeatId)
    local currentOwner = redis.call('GET', lockKey)
    if currentOwner and currentOwner ~= userId then
        return redis.error_reply("Seat " .. tostring(item.eventSeatId) .. " is already locked by another user")
    end
end

-- validate every standing request before any write (a script error does not roll back earlier writes)
local requestedPerSector = {}
for _, item in ipairs(newCartStandingItems) do
    local sectorKey = tostring(item.eventSectorId)
    local availableTicketsKey = "event:" .. eventId .. ":eventSectorId:" .. sectorKey .. ":availableTickets"
    local currentAvailable = redis.call('GET', availableTicketsKey)
    if not currentAvailable then
        return redis.error_reply("Available tickets count not initialized in Redis for sector " .. sectorKey)
    end

    requestedPerSector[sectorKey] = (requestedPerSector[sectorKey] or 0) + tonumber(item.quantity)
    if requestedPerSector[sectorKey] > tonumber(currentAvailable) then
        return redis.error_reply("Provided number of standing tickets exceeded number of available tickets")
    end
end

for _, item in ipairs(newCartSeatedItems) do
    local lockKey = "lock:event:" .. eventId .. ":seat:" .. tostring(item.eventSeatId)
    redis.call('SET', lockKey, userId, 'EX', 300)
    item["@class"] = "org.ticketf_backend.redis.CartSeatedItemRedisModel"
    table.insert(cart.seatedItems, item)
end

for _, item in ipairs(newCartStandingItems) do
    local availableTicketsKey = "event:" .. eventId .. ":eventSectorId:" .. tostring(item.eventSectorId) .. ":availableTickets"
    redis.call('DECRBY', availableTicketsKey, tonumber(item.quantity))
    item["@class"] = "org.ticketf_backend.redis.CartStandingItemRedisModel"
    table.insert(cart.standingItems, item)
end

cart.temporaryTotalAmount = math.floor((cart.temporaryTotalAmount + totalAmount) * 100 + 0.5) / 100

local updatedCartJson = encodeCart(cart)
redis.call('SET', cartKey, updatedCartJson, 'EX', 300)

return "OK"
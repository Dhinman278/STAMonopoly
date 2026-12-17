package com.stamonopoly.backend.domain;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class PropertyRegistry {
    private final Map<String, PropertyData> dataById;
    private final Map<String, PropertyState> stateById;

    private PropertyRegistry(Map<String, PropertyData> dataById, Map<String, PropertyState> stateById) {
        this.dataById = Map.copyOf(dataById);
        this.stateById = Map.copyOf(stateById);
    }

    public static PropertyRegistry standard() {
        Map<String, PropertyData> data = new HashMap<>();
        Map<String, PropertyState> states = new HashMap<>();

        addProperty(data, states, "south-01", "Coffee Clicker w/ Friends", ColorGroup.PURPLE_1,
                60, 2, 10, 30, 90, 160, 250, 50, 50, 30);
        addProperty(data, states, "south-03", "Stock Image Coffee Clicker", ColorGroup.PURPLE_1,
                60, 4, 20, 60, 180, 320, 450, 50, 50, 30);

        addProperty(data, states, "south-06", "Rebooted Coffee Clicker", ColorGroup.LIGHT_BLUE,
                100, 6, 30, 90, 270, 400, 550, 50, 50, -1);
        addProperty(data, states, "south-08", "Kivy Clicker", ColorGroup.LIGHT_BLUE,
                100, 6, 30, 90, 270, 400, 550, 50, 50, -1);
        addProperty(data, states, "south-09", "Coffee Clicker Reloaded", ColorGroup.LIGHT_BLUE,
                120, 9, 40, 100, 300, 450, 600, 50, 50, -1);

        addProperty(data, states, "west-09", "Josh's Coffee Shop", ColorGroup.PURPLE_2,
                140, 10, 50, 150, 450, 625, 750, 100, 100, 70);
        addProperty(data, states, "west-07", "Thought Clicker", ColorGroup.PURPLE_2,
                140, 10, 50, 150, 450, 625, 750, 100, 100, 70);
        addProperty(data, states, "west-06", "Injury History App", ColorGroup.PURPLE_2,
                160, 12, 60, 180, 500, 700, 900, 100, 100, 90);

        addProperty(data, states, "west-04", "Duck Clicker", ColorGroup.ORANGE,
                180, 14, 70, 200, 550, 750, 950, 100, 100, 90);
        addProperty(data, states, "west-02", "Kiddie Crawler", ColorGroup.ORANGE,
                180, 14, 70, 200, 550, 750, 950, 100, 100, 90);
        addProperty(data, states, "west-01", "Carnivore Candyland", ColorGroup.ORANGE,
                200, 16, 80, 220, 600, 800, 1000, 100, 100, 100);

        addProperty(data, states, "north-01", "Candyland: The Reckoning", ColorGroup.RED,
                220, 18, 90, 250, 700, 875, 1050, 150, 150, 110);
        addProperty(data, states, "north-03", "Sound Breaker", ColorGroup.RED,
                220, 18, 90, 250, 700, 875, 1050, 150, 150, 110);
        addProperty(data, states, "north-04", "Dark Candyland", ColorGroup.RED,
                240, 20, 100, 300, 750, 925, 1100, 150, 150, 120);

        addProperty(data, states, "north-06", "SKAM RPG", ColorGroup.YELLOW,
                260, 22, 110, 330, 800, 975, 1150, 150, 150, 130);
        addProperty(data, states, "north-07", "Chicken Land", ColorGroup.YELLOW,
                260, 22, 110, 330, 800, 975, 1150, 150, 150, 130);
        addProperty(data, states, "north-09", "Pizza Clicker", ColorGroup.YELLOW,
                280, 24, 120, 360, 850, 1025, 1200, 150, 150, 140);

        addProperty(data, states, "east-01", "President Clicker", ColorGroup.GREEN,
                300, 26, 130, 390, 900, 1100, 1275, 200, 200, 150);
        addProperty(data, states, "east-02", "Monopoly Clicker", ColorGroup.GREEN,
                300, 26, 130, 390, 900, 1100, 1275, 200, 200, 150);
        addProperty(data, states, "east-04", "AI Pizza Adventure", ColorGroup.GREEN,
                320, 28, 150, 450, 1000, 1200, 1400, 200, 200, 60);

        addProperty(data, states, "east-07", "Oregon Trail Clicker", ColorGroup.DARK_BLUE,
                350, 35, 175, 500, 1100, 1300, 1500, 200, 200, 175);
        addProperty(data, states, "east-09", "Random Tuesday", ColorGroup.DARK_BLUE,
                400, 50, 200, 600, 1400, 1700, 2000, 200, 200, 200);

        addSprint(data, states, "south-05", "SPRINT ONE");
        addSprint(data, states, "west-05", "SPRINT TWO");
        addSprint(data, states, "north-05", "SPRINT THREE");
        addSprint(data, states, "east-05", "SPRINT FOUR");

        addUtility(data, states, "west-08", "Github Desktop");
        addUtility(data, states, "north-08", "VISUAL STUDIO CODE");

        return new PropertyRegistry(data, states);
    }

    private static void addProperty(Map<String, PropertyData> data, Map<String, PropertyState> states,
                                    String spaceId, String name, ColorGroup colorGroup,
                                    int purchasePrice, int baseRent, int rent1, int rent2,
                                    int rent3, int rent4, int serverRent, int computerCost,
                                    int serverCost, int mortgageValue) {
        PropertyData propertyData = new PropertyData(
                spaceId, name, colorGroup, purchasePrice, baseRent, rent1, rent2,
                rent3, rent4, serverRent, computerCost, serverCost, mortgageValue,
                false, false);
        data.put(spaceId, propertyData);
        states.put(spaceId, new PropertyState(spaceId, null, 0, 0, false));
    }

    private static void addSprint(Map<String, PropertyData> data, Map<String, PropertyState> states,
                                  String spaceId, String name) {
        PropertyData propertyData = new PropertyData(
                spaceId, name, null, 200, 0, 0, 0, 0, 0, 0, 0, 0, 100, true, false);
        data.put(spaceId, propertyData);
        states.put(spaceId, new PropertyState(spaceId, null, 0, 0, false));
    }

    private static void addUtility(Map<String, PropertyData> data, Map<String, PropertyState> states,
                                   String spaceId, String name) {
        PropertyData propertyData = new PropertyData(
                spaceId, name, null, 150, 0, 0, 0, 0, 0, 0, 0, 0, 75, false, true);
        data.put(spaceId, propertyData);
        states.put(spaceId, new PropertyState(spaceId, null, 0, 0, false));
    }

    public PropertyData dataFor(String spaceId) {
        PropertyData data = dataById.get(spaceId);
        if (data == null) {
            throw new IllegalArgumentException("Unknown property space ID: " + spaceId);
        }
        return data;
    }

    public PropertyState stateFor(String spaceId) {
        PropertyState state = stateById.get(spaceId);
        if (state == null) {
            throw new IllegalArgumentException("Unknown property space ID: " + spaceId);
        }
        return state;
    }

    public List<PropertyData> data() {
        return List.copyOf(dataById.values());
    }

    public boolean isPurchasable(String spaceId) {
        PropertyData data = dataById.get(spaceId);
        return data != null && (data.isSprint() || data.isUtility() || data.colorGroup() != null);
    }

    public boolean isOwned(String spaceId) {
        PropertyState state = stateById.get(spaceId);
        return state != null && state.isOwned();
    }

    public Integer ownerFor(String spaceId) {
        PropertyState state = stateById.get(spaceId);
        return state != null ? state.ownerId() : null;
    }

    public boolean isMortgaged(String spaceId) {
        PropertyState state = stateById.get(spaceId);
        return state != null && state.isMortgaged();
    }

    public int computerCount(String spaceId) {
        PropertyState state = stateById.get(spaceId);
        return state != null ? state.computers() : 0;
    }

    public int serverCount(String spaceId) {
        PropertyState state = stateById.get(spaceId);
        return state != null ? state.servers() : 0;
    }

    public List<String> propertiesByOwner(int ownerId) {
        return stateById.entrySet().stream()
                .filter(entry -> entry.getValue().ownerId() != null
                        && entry.getValue().ownerId() == ownerId)
                .map(Map.Entry::getKey)
                .toList();
    }

    public List<String> sprintsByOwner(int ownerId) {
        return stateById.entrySet().stream()
                .filter(entry -> {
                    PropertyState state = entry.getValue();
                    PropertyData data = dataById.get(entry.getKey());
                    return state.ownerId() != null && state.ownerId() == ownerId
                            && data != null && data.isSprint();
                })
                .map(Map.Entry::getKey)
                .toList();
    }

    public int utilitiesOwnedBy(int ownerId) {
        return (int) stateById.entrySet().stream()
                .filter(entry -> {
                    PropertyState state = entry.getValue();
                    PropertyData data = dataById.get(entry.getKey());
                    return state.ownerId() != null && state.ownerId() == ownerId
                            && data != null && data.isUtility();
                })
                .count();
    }

    public boolean ownsCompleteColorGroup(int ownerId, ColorGroup colorGroup) {
        List<String> groupProperties = dataById.entrySet().stream()
                .filter(entry -> entry.getValue().colorGroup() != null
                        && entry.getValue().colorGroup() == colorGroup)
                .map(Map.Entry::getKey)
                .toList();
        return !groupProperties.isEmpty()
                && groupProperties.stream().allMatch(pid -> {
                    PropertyState state = stateById.get(pid);
                    return state != null && state.ownerId() != null && state.ownerId() == ownerId;
                });
    }

    public int totalComputersForOwner(int ownerId) {
        return stateById.entrySet().stream()
                .filter(entry -> entry.getValue().ownerId() != null
                        && entry.getValue().ownerId() == ownerId)
                .mapToInt(entry -> computerCount(entry.getKey()))
                .sum();
    }

    public int totalServersForOwner(int ownerId) {
        return stateById.entrySet().stream()
                .filter(entry -> entry.getValue().ownerId() != null
                        && entry.getValue().ownerId() == ownerId)
                .mapToInt(entry -> serverCount(entry.getKey()))
                .sum();
    }

    public PropertyRegistry withState(String spaceId, PropertyState state) {
        Map<String, PropertyState> updated = new HashMap<>(stateById);
        updated.put(spaceId, state);
        return new PropertyRegistry(dataById, updated);
    }

    public PropertyRegistry withStates(Map<String, PropertyState> updatedStates) {
        Map<String, PropertyState> updated = new HashMap<>(stateById);
        updated.putAll(updatedStates);
        return new PropertyRegistry(dataById, updated);
    }
}

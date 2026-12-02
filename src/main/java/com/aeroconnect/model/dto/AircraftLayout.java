package com.aeroconnect.model.dto;

/**
 * AircraftLayout DTO — describes aircraft cabin structure for rendering.
 * Used to dynamically build seat map based on aircraft type.
 */
public class AircraftLayout {

    private Long            aircraftId;
    private String          model;
    private String          manufacturer;
    private int             totalRows;
    private int             seatsPerRow;       // Flattened seat count per row
    private String          layoutType;        // e.g., "3-3", "2-3-2", "2-2"
    private int[]           seatsPerRowBySection; // Seats in each section
    private String[]        sectionNames;      // Section labels (Cockpit, Business, Economy, Galley)

    // 2D seat map for rendering: seats[row][col]
    // Each element is seat_id or null (aisle/gap)
    private Long[][]        seatMap;

    public AircraftLayout() {}

    public AircraftLayout(Long aircraftId, String model, String manufacturer, int totalRows) {
        this.aircraftId = aircraftId;
        this.model = model;
        this.manufacturer = manufacturer;
        this.totalRows = totalRows;
    }

    // ---- getters & setters ----

    public Long getAircraftId() { return aircraftId; }
    public void setAircraftId(Long aircraftId) { this.aircraftId = aircraftId; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getManufacturer() { return manufacturer; }
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }

    public int getTotalRows() { return totalRows; }
    public void setTotalRows(int totalRows) { this.totalRows = totalRows; }

    public int getSeatsPerRow() { return seatsPerRow; }
    public void setSeatsPerRow(int seatsPerRow) { this.seatsPerRow = seatsPerRow; }

    public String getLayoutType() { return layoutType; }
    public void setLayoutType(String layoutType) { this.layoutType = layoutType; }

    public int[] getSeatsPerRowBySection() { return seatsPerRowBySection; }
    public void setSeatsPerRowBySection(int[] seatsPerRowBySection) { this.seatsPerRowBySection = seatsPerRowBySection; }

    public String[] getSectionNames() { return sectionNames; }
    public void setSectionNames(String[] sectionNames) { this.sectionNames = sectionNames; }

    public Long[][] getSeatMap() { return seatMap; }
    public void setSeatMap(Long[][] seatMap) { this.seatMap = seatMap; }
}

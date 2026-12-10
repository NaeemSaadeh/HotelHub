package hotelhub.model;

public record Booking(DateRange getDates, Money getTotal, boolean countsForOccupancy, boolean countsForRevenue) {}

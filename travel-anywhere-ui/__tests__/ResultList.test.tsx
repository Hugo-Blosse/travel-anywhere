import React from "react";
import { render, screen } from "@testing-library/react";
import { describe, it, expect, vi } from "vitest";
import ResultList from "@/components/ResultList";
import { Category, LocationData } from "@/data/types/GeoLocations.types";

const sampleMarkers: LocationData[] = [
  {
    Id: "H1",
    Latitude: 50.06,
    Longitude: 19.91,
    Category: Category.HOTEL,
    City: "Krakow",
    Country: "PL",
    Distance: 1.2,
    Name: "Grand Hotel",
    Street: "Rynek 1",
    Zip: "30-001",
  },
  {
    Id: "C1",
    Latitude: 50.05,
    Longitude: 19.93,
    Category: Category.CAR,
    City: "Krakow",
    Country: "PL",
    Distance: 0.8,
    Name: "Fast Car Rental",
    Street: "Krakowska 10",
    Zip: "30-002",
  },
];

describe("ResultList", () => {
  const ref = React.createRef<HTMLDivElement | null>();

  it("renders only markers matching selected categories", () => {
    render(
      <ResultList
        loading={false}
        markers={sampleMarkers}
        categories={[Category.CAR]}
        currentLocationRef={ref}
        selectedLocation={null}
        setSelected={vi.fn()}
      />
    );

    expect(screen.queryByText("Grand Hotel")).not.toBeInTheDocument();
    expect(screen.getByText("Fast Car Rental")).toBeInTheDocument();
  });

  it("renders empty state when markers array is empty", () => {
    render(
      <ResultList
        loading={false}
        markers={[]}
        categories={[Category.HOTEL, Category.CAR]}
        currentLocationRef={ref}
        selectedLocation={null}
        setSelected={vi.fn()}
      />
    );

    expect(
      screen.getByText("No results found. Click on map to select different location.")
    ).toBeInTheDocument();
  });


  it("renders zero locations when all category filters are disabled", () => {
    const { container } = render(
      <ResultList
        loading={false}
        markers={sampleMarkers}
        categories={[]}
        currentLocationRef={ref}
        selectedLocation={null}
        setSelected={vi.fn()}
      />
    );

    expect(container.querySelectorAll(".location")).toHaveLength(0);
    expect(
      screen.queryByText("No results found. Click on map to select different location.")
    ).not.toBeInTheDocument();
  });
});

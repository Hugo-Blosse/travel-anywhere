import React from "react";
import { render, screen, fireEvent } from "@testing-library/react";
import { describe, it, expect, vi } from "vitest";
import Location from "@/components/Location";
import { Category, LocationData } from "@/data/types/GeoLocations.types";

const baseMarker: LocationData = {
  Id: "H1",
  Latitude: 50.06,
  Longitude: 19.91,
  Category: Category.HOTEL,
  City: "Krakow",
  Country: "PL",
  Distance: 1.5,
  Name: "Grand Hotel",
  Street: "Rynek 1",
  Zip: "30-001",
};

describe("Location", () => {
  it("renders hotel details, Order link, and triggers setSelected on click", () => {
    const setSelected = vi.fn();
    const { container } = render(
      <Location marker={baseMarker} isSelected={true} setSelected={setSelected} />
    );

    expect(screen.getByText("Grand Hotel")).toBeInTheDocument();
    expect(screen.getByText("Distance: 1.5 KM")).toBeInTheDocument();
    expect(screen.getByText("Address: Rynek 1")).toBeInTheDocument();
    expect(screen.getByText("Category: HOTEL")).toBeInTheDocument();

    const orderButton = screen.getByRole("button", { name: "Order" });
    expect(orderButton).toBeInTheDocument();
    expect(orderButton.closest("a")).toHaveAttribute("href", "/form/H1");

    const card = container.querySelector(".location") as HTMLElement;
    expect(card.className).toContain("selected");
    fireEvent.click(card);
    expect(setSelected).toHaveBeenCalledWith(baseMarker);
  });

  it("omits optional Distance and Address fields when undefined", () => {
    render(
      <Location
        marker={{
          ...baseMarker,
          Distance: undefined,
          Street: undefined,
        }}
        isSelected={false}
        setSelected={vi.fn()}
      />
    );

    expect(screen.getByText("Grand Hotel")).toBeInTheDocument();
    expect(screen.queryByText(/Distance:/)).not.toBeInTheDocument();
    expect(screen.queryByText(/Address:/)).not.toBeInTheDocument();
  });
});

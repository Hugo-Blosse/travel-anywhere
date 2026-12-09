import React from "react";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, it, expect, vi } from "vitest";
import HotelReservationForm from "@/components/HotelReservationForm";

function offsetDate(days: number): string {
  const date = new Date();
  date.setDate(date.getDate() + days);
  return date.toISOString().split("T")[0];
}

describe("HotelReservationForm", () => {
  it("submits form data when all fields satisfy validation rules", async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn();
    render(<HotelReservationForm error={null} onSubmit={onSubmit} />);

    await user.type(screen.getByLabelText("First name"), "Jan");
    await user.type(screen.getByLabelText("Last name"), "Kowalski");
    await user.type(screen.getByLabelText("Birth Date"), "1995-05-15");
    await user.type(screen.getByLabelText("Email"), "jan.kowalski@example.com");
    await user.type(screen.getByLabelText("Start Date"), offsetDate(5));
    await user.type(screen.getByLabelText("End Date"), offsetDate(8));
    await user.type(screen.getByLabelText("Number Of Guests"), "2");

    await user.click(screen.getByRole("button", { name: "Submit" }));

    await waitFor(() => {
      expect(onSubmit).toHaveBeenCalledTimes(1);
    });
    expect(onSubmit).toHaveBeenCalledWith(
      expect.objectContaining({
        firstName: "Jan",
        lastName: "Kowalski",
        email: "jan.kowalski@example.com",
        numberOfGuests: 2,
      })
    );
  });

  it("shows validation errors and blocks submit for invalid boundary values", async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn();
    render(<HotelReservationForm error={null} onSubmit={onSubmit} />);

    await user.type(screen.getByLabelText("First name"), "A".repeat(41));
    await user.type(screen.getByLabelText("Birth Date"), offsetDate(10));
    await user.type(screen.getByLabelText("Email"), "not-an-email");
    await user.type(screen.getByLabelText("Start Date"), offsetDate(10));
    await user.type(screen.getByLabelText("End Date"), offsetDate(5));
    await user.type(screen.getByLabelText("Number Of Guests"), "11");

    await user.click(screen.getByRole("button", { name: "Submit" }));

    await waitFor(() => {
      expect(screen.getByText("Max 40 characters")).toBeInTheDocument();
      expect(screen.getByText("Required")).toBeInTheDocument();
      expect(screen.getByText("Birth date cannot be in the future")).toBeInTheDocument();
      expect(screen.getByText("Invalid email address")).toBeInTheDocument();
      expect(screen.getByText("Max 10 guests")).toBeInTheDocument();
    });
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it("shows validation error when end date is before start date", async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn();
    render(<HotelReservationForm error={null} onSubmit={onSubmit} />);

    await user.type(screen.getByLabelText("First name"), "Jan");
    await user.type(screen.getByLabelText("Last name"), "Kowalski");
    await user.type(screen.getByLabelText("Birth Date"), "1995-05-15");
    await user.type(screen.getByLabelText("Email"), "jan.kowalski@example.com");
    await user.type(screen.getByLabelText("Start Date"), offsetDate(10));
    await user.type(screen.getByLabelText("End Date"), offsetDate(5));
    await user.type(screen.getByLabelText("Number Of Guests"), "2");

    await user.click(screen.getByRole("button", { name: "Submit" }));

    await waitFor(() => {
      expect(screen.getByText("End date must be after start date")).toBeInTheDocument();
    });
    expect(onSubmit).not.toHaveBeenCalled();
  });


});

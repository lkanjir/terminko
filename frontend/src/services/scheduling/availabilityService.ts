import type { AvailabilityDoctor, AvailabilitySlot } from "../../types/scheduling/availability";
import api from "../api";

export const availabilityPath = "/availability";

export const availabilityService = {
  getSlots(params: {
    doctorId?: number;
    specializationId?: number;
    from: string;
    to: string;
    durationMinutes?: number;
    limit?: number;
  }): Promise<AvailabilitySlot[]> {
    return api.get(availabilityPath, { params }).then((r) => r.data);
  },

  getAvailableDoctors(params: {
    specializationId?: number;
    from?: string;
    to?: string;
    at?: string;
    date?: string;
    durationMinutes?: number;
    limit?: number;
  }): Promise<AvailabilityDoctor[]> {
    return api.get(`${availabilityPath}/available-doctors`, { params }).then((r) => r.data);
  },
};

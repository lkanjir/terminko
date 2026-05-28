export interface AvailabilitySlot {
  doctorId: number;
  doctorName: string;
  specializationId: number;
  specializationName: string;
  startsAt: string;
  endsAt: string;
  durationMinutes: number;
}

export interface AvailabilityDoctor {
  doctorId: number;
  doctorName: string;
  specializationId: number;
  specializationName: string;
  firstAvailableStartsAt: string;
  firstAvailableEndsAt: string;
  durationMinutes: number;
}

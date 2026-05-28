import { useQuery } from "@tanstack/react-query";
import { availabilityPath, availabilityService } from "../../services/scheduling/availabilityService";

type AvailabilityParams = {
  doctorId?: number;
  specializationId?: number;
  from: string | null;
  to: string | null;
  durationMinutes?: number;
  limit?: number;
  enabled?: boolean;
};

export function useAvailability(params: AvailabilityParams) {
  return useQuery({
    queryKey: [availabilityPath, params],
    queryFn: () =>
      availabilityService.getSlots({
        doctorId: params.doctorId,
        specializationId: params.specializationId,
        from: params.from!,
        to: params.to!,
        durationMinutes: params.durationMinutes,
        limit: params.limit,
      }),
    enabled: params.enabled !== false && params.from != null && params.to != null,
  });
}

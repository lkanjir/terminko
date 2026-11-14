import { useQuery } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import { useAuth } from "../../auth/useAuth";
import { emailRefreshInterval, shouldRefreshEmailHistory } from "../../features/calendar/appointmentEmailDelivery";
import { appointmentPath, appointmentService } from "../../services/scheduling/appointmentService";
import type { Appointment } from "../../types/scheduling/appointment";

export function useAppointmentEmailNotifications(appointment: Appointment, now: number) {
    const { isAdmin } = useAuth();

    return useQuery({
        queryKey: [appointmentPath, appointment.id, "email-notifications"],
        queryFn: () => appointmentService.getEmailNotifications(appointment.id),
        enabled: isAdmin,
        retry: (count, error) => {
            const status = isAxiosError(error) ? error.response?.status : undefined;
            return status !== 401 && status !== 403 && status !== 404 && count < 3;
        },
        refetchInterval: (query) => query.state.status !== "error" && shouldRefreshEmailHistory(appointment, query.state.data, now)
            ? emailRefreshInterval
            : false,
    });
}

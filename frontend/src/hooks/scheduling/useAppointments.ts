import { useQuery, useMutation, useQueryClient, type QueryClient } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import { availabilityPath } from "../../services/scheduling/availabilityService";
import { appointmentPath,appointmentService } from "../../services/scheduling/appointmentService";
import type {
    AppointmentStatus,
    RescheduleAppointmentPayload,
    UpdateAppointmentDetailsPayload,
    UpdateAppointmentStatusPayload,
} from "../../types/scheduling/appointment";

function refreshAppointments(queryClient: QueryClient, refreshAvailability = true) {
    const appointments = queryClient.invalidateQueries({ queryKey: [appointmentPath] });
    return refreshAvailability
        ? Promise.all([appointments, queryClient.invalidateQueries({ queryKey: [availabilityPath] })])
        : appointments;
}

export function useAppointments(params: { doctorId?: number; from: string | null; to: string | null; status?: AppointmentStatus; enabled?: boolean }){
    return useQuery({
        queryKey:[appointmentPath, params],
        queryFn:()=>appointmentService.getAll({
            doctorId: params.doctorId,
            from: params.from!,
            to: params.to!,
            status: params.status,
        }),
        enabled: params.enabled !== false && params.from != null && params.to != null
    });
}

export function useAppointment(id: number | null) {
    return useQuery({
        queryKey:[appointmentPath,id],
        queryFn:()=>appointmentService.getById(id!),
        enabled: id != null,
        retry: (count, error) => {
            const status = isAxiosError(error) ? error.response?.status : undefined;
            return status !== 401 && status !== 403 && status !== 404 && count < 3;
        },
    });
}

export function useCreateAppointment(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:appointmentService.create,
        onSuccess: (appointment) => {
            queryClient.setQueryData([appointmentPath, appointment.id], appointment);
            return refreshAppointments(queryClient);
        },
    });
}

export function useUpdateAppointmentStatus(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:({id,payload}:{id:number,payload:UpdateAppointmentStatusPayload})=>appointmentService.updateStatus(id,payload),
        onSuccess: (appointment) => {
            queryClient.setQueryData([appointmentPath, appointment.id], appointment);
            return refreshAppointments(queryClient);
        },
    });
}

export function useRescheduleAppointment(id: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: (payload: RescheduleAppointmentPayload) => appointmentService.reschedule(id, payload),
        onSuccess: (appointment) => {
            queryClient.setQueryData([appointmentPath, id], appointment);
            return refreshAppointments(queryClient);
        },
        onError: (error) => {
            if (isAxiosError(error) && [400, 404, 409].includes(error.response?.status ?? 0)) {
                return refreshAppointments(queryClient);
            }
        },
    });
}

export function useUpdateAppointmentDetails(id: number) {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: (payload: UpdateAppointmentDetailsPayload) => appointmentService.updateDetails(id, payload),
        onSuccess: (appointment) => {
            queryClient.setQueryData([appointmentPath, id], appointment);
            return refreshAppointments(queryClient, false);
        },
        onError: (error) => {
            if (isAxiosError(error) && error.response?.status === 404) {
                return refreshAppointments(queryClient, false);
            }
        },
    });
}

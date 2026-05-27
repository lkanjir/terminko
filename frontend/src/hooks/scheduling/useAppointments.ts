import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { availabilityPath } from "../../services/scheduling/availabilityService";
import { appointmentPath,appointmentService } from "../../services/scheduling/appointmentService";
import type { AppointmentStatus,UpdateAppointmentStatusPayload } from "../../types/scheduling/appointment";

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

export function useAppointment(id:number){
    return useQuery({
        queryKey:[appointmentPath,id],
        queryFn:()=>appointmentService.getById(id)
    });
}

export function useCreateAppointment(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:appointmentService.create,
        onSuccess:async()=> {
            await Promise.all([
                queryClient.invalidateQueries({queryKey:[appointmentPath]}),
                queryClient.invalidateQueries({queryKey:[availabilityPath]}),
            ]);
        }
    });
}

export function useUpdateAppointmentStatus(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:({id,payload}:{id:number,payload:UpdateAppointmentStatusPayload})=>appointmentService.updateStatus(id,payload),
        onSuccess:async()=> {
            await Promise.all([
                queryClient.invalidateQueries({queryKey:[appointmentPath]}),
                queryClient.invalidateQueries({queryKey:[availabilityPath]}),
            ]);
        }
    });
}

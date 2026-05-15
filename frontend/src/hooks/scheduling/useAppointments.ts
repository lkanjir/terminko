import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { appointmentPath,appointmentService } from "../../services/scheduling/appointmentService";
import type { UpdateAppointmentPayload } from "../../types/scheduling/appointment";

export function useAppointments(){
    return useQuery({
        queryKey:[appointmentPath],
        queryFn:appointmentService.getAll
    });
}

export function useAppointment(id:number){
    return useQuery({
        queryKey:[appointmentPath],
        queryFn:()=>appointmentService.getById(id)
    });
}

export function useCreateAppointment(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:appointmentService.create,
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[appointmentPath]})
    });
}

export function useUpdateAppointment(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:({id,payload}:{id:number,payload:UpdateAppointmentPayload})=>appointmentService.update(id,payload),
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[appointmentPath]})
    });
}

export function useDeleteAppointment(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:appointmentService.delete,
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[appointmentPath]})
    });
}
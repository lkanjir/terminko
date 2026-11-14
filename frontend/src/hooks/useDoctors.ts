import { useQuery,useMutation,useQueryClient } from "@tanstack/react-query";
import { doctorsPath,doctorService } from "../services/doctorService";
import type { Doctor, UpdateDoctorPayload } from "../types/doctor";
import { availabilityPath } from "../services/scheduling/availabilityService";

export function useDoctors(){
    return useQuery({
        queryKey:[doctorsPath],
        queryFn:doctorService.getAll
    });
}

export function useDoctor(id:number){
    return useQuery({
        queryKey:[doctorsPath,id],
        queryFn:()=>doctorService.getById(id)
    });
}

export function useCreateDoctor(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:doctorService.create,
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[doctorsPath]})
    });
}

export function useUpdateDoctor(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:({id,payload}:{id:number,payload:UpdateDoctorPayload})=>doctorService.update(id,payload),
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[doctorsPath]})
    });
}

export function useUpdateDoctorActive() {
    const queryClient = useQueryClient();

    return useMutation({
        mutationFn: ({ id, active }: { id: number; active: boolean }) => doctorService.updateActive(id, active),
        onSuccess: async (doctor) => {
            queryClient.setQueryData([doctorsPath, doctor.id], doctor);
            queryClient.setQueryData<Doctor[]>([doctorsPath], (doctors) =>
                doctors?.map((item) => item.id === doctor.id ? doctor : item),
            );
            await Promise.all([
                queryClient.invalidateQueries({ queryKey: [doctorsPath] }),
                queryClient.invalidateQueries({ queryKey: [availabilityPath] }),
            ]);
        },
    });
}

export function useDeleteDoctor(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:doctorService.delete,
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[doctorsPath]})
    });
}

export function useDoctorCount(){
    return useQuery({
        queryKey:[doctorsPath,"count"],
        queryFn:doctorService.getCount
    });
}

export function useWorkingDoctorCount(){
    return useQuery({
        queryKey:[doctorsPath,"count","working"],
        queryFn:doctorService.getWorkingCount
    });
}

export function useOnLeaveDoctorCount(){
    return useQuery({
        queryKey:[doctorsPath,"count","on-leave"],
        queryFn:doctorService.getOnLeaveCount
    });
}

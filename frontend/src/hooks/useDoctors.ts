import { useQuery,useMutation,useQueryClient } from "@tanstack/react-query";
import { doctorService } from "../services/doctorService";
import type { UpdateDoctorPayload } from "../types/doctor";

const doctorsPath="/doctors";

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

export function useDeleteDoctor(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:doctorService.delete,
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[doctorsPath]})
    });
}
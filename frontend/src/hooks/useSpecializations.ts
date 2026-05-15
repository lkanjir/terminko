import { useQuery,useMutation,useQueryClient } from "@tanstack/react-query";
import { specializationService } from "../services/specializationService";
import type { UpdateSpecializationPayload } from "../types/specialization";

const specializationsPath="/specializations";

export function useSpecializations(){
    return useQuery({
        queryKey:[specializationsPath],
        queryFn:specializationService.getAll
    });
}

export function useSpecialization(id:number){
    return useQuery({
        queryKey:[specializationsPath,id],
        queryFn:()=>specializationService.getById(id)
    });
}

export function useCreateSpecialization(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:specializationService.create,
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[specializationsPath]})
    });
}

export function useUpdateSpecialization(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:({id,payload}:{id:number,payload:UpdateSpecializationPayload})=>specializationService.update(id,payload),
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[specializationsPath]})
    });
}

export function useDeleteSpecialization(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:specializationService.delete,
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[specializationsPath]})
    });
}
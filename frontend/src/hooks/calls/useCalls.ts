import { useQuery,useMutation,useQueryClient } from "@tanstack/react-query";
import { callPath,callService } from "../../services/calls/callService";
import type { UpdateCallPayload } from "../../types/calls/call";

export function useCalls(){
    return useQuery({
        queryKey:[callPath],
        queryFn:callService.getAll
    });
}

export function useCall(id:number){
    return useQuery({
        queryKey:[callPath],
        queryFn:()=>callService.getById(id)
    });
}

export function useCreateCall(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:callService.create,
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[callPath]})
    });
}

export function useUpdateCall(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:({id,payload}:{id:number,payload:UpdateCallPayload})=>callService.update(id,payload),
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[callPath]})
    });
}

export function useDeleteCall(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:callService.delete,
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[callPath]})
    });
}
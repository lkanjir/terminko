import { useQuery,useMutation,useQueryClient } from "@tanstack/react-query";
import { callPath,callService } from "../../services/calls/callService";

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

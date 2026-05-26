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
        queryKey:[callPath,id],
        queryFn:()=>callService.getById(id),
        enabled:Number.isFinite(id) && id > 0
    });
}

export function useCreateCall(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:callService.create,
        onSuccess:()=>queryClient.invalidateQueries({queryKey:[callPath]})
    });
}

export function useCallCount(){
    return useQuery({
        queryKey:[callPath,"count"],
        queryFn:callService.getCount
    });
}

export function useAverageCallDuration(){
    return useQuery({
        queryKey:[callPath,"avg-duration"],
        queryFn:callService.getAverageDuration
    });
}

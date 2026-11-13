import { useQuery,useMutation,useQueryClient } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import { callPath,callService } from "../../services/calls/callService";
import type { UpdateCallStatusPayload } from "../../types/calls/call";
import { callMessagesKey } from "./useCallMessages";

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

export function useUpdateCallStatus(id: number) {
    const queryClient = useQueryClient();

    return useMutation({
        mutationFn: (payload: UpdateCallStatusPayload) => callService.updateStatus(id, payload),
        onSuccess: (call) => {
            queryClient.setQueryData([callPath, id], call);
            return queryClient.invalidateQueries({ queryKey: [callPath] });
        },
        onError: async (error) => {
            if (isAxiosError(error) && error.response?.status === 409) {
                await Promise.all([
                    queryClient.invalidateQueries({ queryKey: [callPath] }),
                    queryClient.invalidateQueries({ queryKey: callMessagesKey(id) }),
                ]);
            }
        },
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

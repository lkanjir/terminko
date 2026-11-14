import { useMutation,useQuery,useQueryClient } from "@tanstack/react-query";
import { callMessageService } from "../../services/calls/callMessageService";
import { callPath } from "../../services/calls/callService";
import type { CompleteCallWithTranscriptPayload } from "../../types/calls/callMessage";

export const callMessagesKey = (id: number) => [`${callPath}/${id}/messages`];

export function useCallMessages(id:number){
    return useQuery({
        queryKey:callMessagesKey(id),
        queryFn:()=>callMessageService.getAll(id),
        enabled:Number.isFinite(id) && id > 0
    });
}

export function useCompleteCallWithTranscript(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:({id,payload}:{id:number,payload:CompleteCallWithTranscriptPayload})=>callMessageService.completeWithTranscript(id,payload),
        onSuccess:(_,{id})=>{
            queryClient.invalidateQueries({queryKey:callMessagesKey(id)});
            queryClient.invalidateQueries({queryKey:[callPath,id]});
            queryClient.invalidateQueries({queryKey:[callPath]});
        }
    });    
}

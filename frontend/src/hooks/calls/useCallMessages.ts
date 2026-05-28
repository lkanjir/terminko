import { useMutation,useQuery,useQueryClient } from "@tanstack/react-query";
import { callMessageService } from "../../services/calls/callMessageService";
import { callPath } from "../../services/calls/callService";
import type { CreateCallMessagePayload } from "../../types/calls/callMessage";

export function useCallMessages(id:number){
    return useQuery({
        queryKey:[`${callPath}/${id}/messages`],
        queryFn:()=>callMessageService.getAll(id),
        enabled:Number.isFinite(id) && id > 0
    });
}

export function useAppendMessage(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:({id,payload}:{id:number,payload:CreateCallMessagePayload})=>callMessageService.append(id,payload),
        onSuccess:(_,{id})=>queryClient.invalidateQueries({queryKey:[`${callPath}/${id}/messages`]})
    });    
}

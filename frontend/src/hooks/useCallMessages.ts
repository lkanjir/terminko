import { useMutation,useQueryClient } from "@tanstack/react-query";
import { callMessageService } from "../services/callMessageService";
import { callPath } from "../services/callService";
import type { CreateCallMessagePayload } from "../types/call_message";
export function useAppendMessage(){
    const queryClient=useQueryClient();
    return useMutation({
        mutationFn:({id,payload}:{id:number,payload:CreateCallMessagePayload})=>callMessageService.append(id,payload),
        onSuccess:(_,{id})=>queryClient.invalidateQueries({queryKey:[`${callPath}/${id}/messages`]})
    });    
}
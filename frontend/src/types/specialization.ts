export interface Specialization{
    id:number,
    name:string,
    description:string,
    createdAt:string,
    updatedAt:string,
    doctorsCount:number
}

export interface CreateSpecializationPayload{
    name:string,
    description?:string
}

export interface UpdateSpecializationPayload{
    name?:string,
    description?:string
}
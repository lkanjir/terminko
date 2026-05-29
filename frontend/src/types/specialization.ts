export interface Specialization{
    id:number,
    name:string,
    description:string,
    doctorsCount?:number,
    createdAt:string,
    updatedAt:string
}

export interface CreateSpecializationPayload{
    name:string,
    description?:string
}

export interface UpdateSpecializationPayload{
    name?:string,
    description?:string
}

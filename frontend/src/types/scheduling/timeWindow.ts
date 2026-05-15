export interface TimeWindow {
    startTime: string;
    endTime: string;
    endsNextDay: boolean;
}

export interface TimeWindowPayload {
    startTime: string;
    endTime: string;
    endsNextDay?: boolean;
}
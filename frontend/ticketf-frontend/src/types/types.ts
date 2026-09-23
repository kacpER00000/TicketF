export type EventResponse = {
    content: EventItem[];
}

export type EventItem = {
    eventId: number;
    name: string;
    startDate: string;
    endDate: string;
    imgId: string | null;
    imgUrl: string | null;
    locationSummary: LocationSummary;
    organizerSummary: OrganizerSummary;
    eventStatus: string;
    description: string;
    artists: ArtistSummary[];
}

export type EventSummary = {
    eventId: number;
    name: string;
    startDate: string;
    endDate: string;
    imgId: string | null;
    imgUrl: string | null;
    locationSummary: LocationSummary;
    eventStatus: string;
    description: string;
}

export type Artist = {
    artistId: number;
    firstName: string;
    lastName: string;
    birthDate: string;
    birthplace: string;
    description: string;
    imgId: string | null;
    imgUrl: string | null;
    events: EventSummary[]
}

export type ArtistSummary = {
    artistId: number;
    firstName: string;
    lastName: string;
    birthDate: string;
    birthplace: string;
    description: string;
    imgId: string | null;
    imgUrl: string | null;
}

export type LocationSummary={
    locationId: number;
    name: string;
    street: string;
    city: City;
    imgId: string | null;
    imgUrl: string | null;
}

export type OrganizerSummary = {
    organizationId: number;
    shortName: string;
    fullName: string;
    imgId: string | null;
    imgUrl: string | null;
}

export type City = {
    cityId: number;
    cityCode: string;
    cityName: string;
}
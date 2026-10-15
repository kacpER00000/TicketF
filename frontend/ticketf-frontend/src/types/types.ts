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

export type User = {
    email: string;
    firstName: string;
    lastName: string;
    organizerId: number;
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

export type EventSummaryPageable = {
    content: EventSummary[];
    number: number;
    last: boolean;
}

export type LocationSummaryPageable = {
    content: LocationSummary[];
    number: number;
    last: boolean;
}

export type ArtistSummaryPageable = {
    content: ArtistSummary[];
    number: number;
    last: boolean;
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

export type LocationItem = {
    locationId: number;
    name: string;
    street: string;
    city: CitySummary;
    imgId: string | null;
    imgUrl: string | null;
    description: string;
    artistsPerformed: ArtistSummary[];
}

export type LocationSummary={
    locationId: number;
    name: string;
    street: string;
    city: CitySummary;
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

export type CitySummary = {
    cityId: number;
    cityCode: string;
    cityName: string;
    imgId: string | null;
    imgUrl: string | null;
}

export type City = {
    cityId: number;
    cityCode: string;
    cityName: string;
    imgUrl: string | null;
    imgId: string | null;
    description: string;
    locations: LocationSummary[];
    trendingEvents: EventSummary[];
}

export type SearchProposed = {
    events: EventSummary[];
    artists: ArtistSummary[];
    locations: LocationSummary[];
}

export type LoginRequest = {
    email: string;
    password: string;
}

export type RegisterUserRequest = {
    email: string;
    password: string;
    firstName: string;
    lastName: string;
}
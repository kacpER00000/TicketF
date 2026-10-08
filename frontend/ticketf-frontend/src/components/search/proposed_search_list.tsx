"use client"

import {SearchProposed} from "@/types/types";

type ProposedSearchListProps = {
    proposedSearch: SearchProposed
}

const ProposedSearchList = ({proposedSearch}: ProposedSearchListProps) => {
    return(
        <div className="flex flex-col p-8 gap-3 bg-white justify-center rounded-lg shadow-sm">
            <h1 className="text-lg font-semibold tracking-tight">Events ({proposedSearch.events.length}):</h1>
            {proposedSearch.events.map(event =>
                <p key={event.eventId}>{event.name}</p>
            )}
            <hr/>
            <h1 className="text-lg font-semibold tracking-tight">Artists: ({proposedSearch.artists.length}):</h1>
            {proposedSearch.artists.map(artist =>
                <p key={artist.artistId}>{artist.firstName} {artist.lastName}</p>
            )}
            <hr/>
            <h1 className="text-lg font-semibold tracking-tight">Venues: ({proposedSearch.locations.length}):</h1>
            {proposedSearch.locations.map(location =>
                <p key={location.locationId}>{location.name}</p>
            )}
        </div>
    );
}

export default ProposedSearchList;
import {Artist} from "@/types/types";

export const ArtistApi = {
    getTrendingArtists: async (): Promise<Artist[]> =>{
        try{
            const response = await fetch(`${process.env.BACKEND}/artists/recommendations`,{
                method: "GET",
                headers: {
                    "Content-Type": "application/json"
                },
                cache: "no-cache",
            });
            if(!response.ok){
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return []
            }
            return (await response.json()) as Artist[] ?? []
        } catch(error){
            console.error(`API ERROR: ${error}`);
            return []
        }
    }
}
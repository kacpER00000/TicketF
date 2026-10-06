import {City, CitySummary} from "@/types/types";

export const CityApi = {
    getTrendingCities: async () => {
        try{
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/cities/recommendations`,{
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
            return (await response.json()) as CitySummary[] ?? []
        } catch(error){
            console.error(`API ERROR: ${error}`);
            return []
        }
    },
    getCity: async (cityId: string): Promise<City | null> => {
        try{
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/cities/${cityId}`,{
                method: "GET",
                headers: {
                    "Content-Type": "application/json"
                },
                cache: "no-cache",
            })
            if(!response.ok){
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return null
            }
            return (await response.json()) as City ?? null
        } catch(error){
            console.error(`API ERROR: ${error}`);
            return null
        }
    }
}
import { City } from "@/types/types";

export const CityApi = {
    getTrendingCities: async () => {
        try{
            const response = await fetch(`${process.env.BACKEND}/cities/recommendations`,{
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
            return (await response.json()) as City[] ?? []
        } catch(error){
            console.error(`API ERROR: ${error}`);
            return []
        }
    }
}
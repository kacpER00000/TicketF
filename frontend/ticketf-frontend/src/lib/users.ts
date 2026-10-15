import {User} from "@/types/types";

export const UserApi = {
    getUserInfo: async (): Promise<User | null> => {
        try{
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/users/me`,{
                method: "GET",
                credentials: "include",
            });
            if(!response.ok){
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return null;
            }
            return (await response.json()) as User;
        } catch (error) {
            console.error("API Error: ", error);
            return null;
        }
    }
}
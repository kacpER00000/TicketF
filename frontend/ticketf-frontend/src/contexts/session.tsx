"use client"
import {createContext, ReactNode,useContext} from 'react';
import {User} from "@/types/types";
import {UserApi} from "@/lib/users";
import {useQuery, useQueryClient} from "@tanstack/react-query";
import {AuthApi} from "@/lib/auth";
import {useRouter} from "next/navigation";

type LoginSessionContextType = {
    user: User | null;
    isLogged: () => boolean;
    logout: () => void;
}

const LoginSessionContext = createContext<LoginSessionContextType | undefined>(undefined);

export const LoginSessionProvider = ({children}: {children: ReactNode}) => {
    const queryClient = useQueryClient();
    const router = useRouter();
    const { data: user, isLoading } = useQuery({
        queryKey: ['authUser'],
        queryFn: async () => {
            const data = await UserApi.getUserInfo();
            return data || null;
        },
        retry: false,
    });

    const isLogged = (): boolean => {
        return user !== null;
    }

    const logout = async () => {
        try{
            await AuthApi.logout();
        } catch(error) {
            console.error(error);
        } finally {
            await queryClient.invalidateQueries({queryKey: ['authUser']});
            router.push("/");
        }
    }

    if(isLoading) {
        return null;
    }

    return(
        <LoginSessionContext.Provider value={{ user: user || null, isLogged, logout }}>
            {children}
        </LoginSessionContext.Provider>
    );
}

export const useSessionContext = () => {
    const context = useContext(LoginSessionContext);
    if(!context){
        throw new Error("useSessionContext must be used within a LoginSessionProvider");
    }
    return context;
}

import {LoginRequest, RegisterUserRequest} from "@/types/types";

export const AuthApi = {
    registerUser: async (request: RegisterUserRequest): Promise<boolean> => {
        try {
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/auth/register`, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(request),
                cache: "no-cache",
            });
            if (!response.ok) {
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return false;
            }
            return true;
        } catch (error) {
            console.error(`API ERROR: ${error}`);
            return false;
        }
    },
    login: async (request: LoginRequest): Promise<boolean> => {
        try {
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/auth/login`, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(request),
                credentials: "include",
                cache: "no-cache",
            });
            if (!response.ok) {
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return false;
            }
            return true;
        } catch (error) {
            console.error(`API ERROR: ${error}`);
            return false;
        }
    },

    logout: async (): Promise<boolean> => {
        try {
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/auth/logout`, {
                method: "POST",
                credentials: "include",

            });
            if (!response.ok) {
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return false;
            }
            return true;
        } catch (error) {
            console.error(`API ERROR: ${error}`);
            return false;
        }
    }
}
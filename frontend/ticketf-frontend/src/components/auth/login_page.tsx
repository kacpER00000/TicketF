"use client"
import * as z from 'zod'
import {useForm} from "@tanstack/react-form";
import {useRouter} from "next/navigation";
import {useMutation, useQueryClient} from "@tanstack/react-query";
import {LoginRequest, RegisterUserRequest} from "@/types/types";
import {AuthApi} from "@/lib/auth";
import {Button} from "@/components/ui/button";
import {useState} from "react";
import {useSessionContext} from "@/contexts/session";
import Link from "next/link";

const EMAIL_REGEX: string = "^[a-zA-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)+$";

type Errors = Partial<Record<keyof LoginRequest, string>>;

const Login = () => {

    const [form, setFrom] = useState<LoginRequest>({
        email: "",
        password: "",
    });

    const [errors, setErrors] = useState<Errors>({});

    const queryClient = useQueryClient();

    const router = useRouter();

    const loginMutation = useMutation({
        mutationFn: (loginRequest: LoginRequest) => AuthApi.login(loginRequest),
        onSuccess: async () => {
            await queryClient.invalidateQueries({queryKey: ['authUser']});
            router.push("/");
        },
        onError: () => {
            console.log("error");
        }
    })

    const validate = () => {
        const newErrors: Errors = {};
        (Object.keys(form) as (keyof LoginRequest)[]).forEach(key => {
            newErrors[key] = validateField(key, form[key]);
        })
        setErrors(newErrors);
        if(Object.values(newErrors).every(err => !err)){
            loginMutation.mutate(form)
        }
    }

    const handleChange=(e: React.ChangeEvent<HTMLInputElement>) => {
        const name = e.target.name as keyof LoginRequest;
        const value = e.target.value;
        setFrom(prev => ({
            ...prev,
            [name]: value,
        }))
        setErrors(prev => ({...prev, [name]: validateField(name, value)}));
    }

    const inputClass = (name: keyof LoginRequest) =>
        `border p-2 rounded-lg outline-none focus:ring-0 transition-colors ${
            errors[name]
                ? "border-red-500 focus:border-red-600"
                : "border-gray-300 focus:border-gray-500"
        }`;

    const renderField = (name: keyof LoginRequest, label: string, type: string) => (
        <div className="flex flex-col gap-1 text-md font-light">
            <label htmlFor={`${name}Input`}>{label}:</label>
            <input
                type={type}
                name={name}
                id={`${name}Input`}
                value={form[name]}
                onChange={(e) => {
                    handleChange(e)
                }}
                className={inputClass(name)}
            />
            {errors[name] && <p className="text-xs font-extralight text-red-700">{errors[name]}</p>
            }
        </div>
    )

    const validateField = (name: keyof LoginRequest, value: string) => {
        switch (name) {
            case "email":
                if (value.trim() === "") return "E-mail is required";
                if (!value.match(EMAIL_REGEX)) return "E-mail is not correct";
                return "";
            case "password":
                if (value.trim() === "") return "Password is required";
                if (value.length < 6) return "Password must be at least 6 character length";
                return "";
        }
    }



    return(
        <form
            onSubmit={(e) => {
                e.preventDefault();
                e.stopPropagation()
            }}
            className="flex flex-col gap-3"
        >
            {renderField("email","Email","text")}
            {renderField("password","Password","password")}
            <Button onClick={validate} className="w-fit bg-red-600 hover:bg-black transition duration-300" type="button" disabled={loginMutation.isPending}>
                {loginMutation.isPending ? "Logging..." : "Login"}
            </Button>
            <div className="flex items-center gap-2 text-sm font-light">
                <p>New to TicketF?</p>
                <Button className="w-fit bg-red-600 hover:bg-black transition duration-300" type="button">
                    <Link href="/api/auth/register">
                        Register
                    </Link>
                </Button>
            </div>
        </form>
    );
}

export default Login;
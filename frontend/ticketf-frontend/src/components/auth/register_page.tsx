"use client"
import {useRouter} from "next/navigation";
import {useMutation} from "@tanstack/react-query";
import {RegisterUserRequest} from "@/types/types";
import {AuthApi} from "@/lib/auth";
import {Button} from "@/components/ui/button";
import {useState} from "react";

const EMAIL_REGEX: string = "^[a-zA-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)+$";

type Errors = Partial<Record<keyof RegisterUserRequest, string>>;

const Register = () => {

    const [form, setForm] = useState<RegisterUserRequest>({
        email: "",
        password: "",
        firstName: "",
        lastName: "",
    });
    const [errors, setErrors] = useState<Errors>({});
    const [submitError, setSubmitError] = useState<string | undefined>(undefined);

    const router = useRouter();

    const registerMutation = useMutation({
        mutationFn: (request: RegisterUserRequest) => AuthApi.registerUser(request),
        onSuccess: (ok: boolean) => {
            if (ok) {
                router.push("/auth/login");
            } else {
                setSubmitError("Registration failed. Please try again.");
            }
        },
        onError: () => {
            setSubmitError("Registration failed. Please try again.");
        }
    })

    const validateField = (name: keyof RegisterUserRequest, value: string): string => {
        switch (name) {
            case "email":
                if (value.trim() === "") return "E-mail is required";
                if (!value.match(EMAIL_REGEX)) return "E-mail is not correct";
                return "";
            case "password":
                if (value.trim() === "") return "Password is required";
                if (value.length < 6) return "Password must be at least 6 character length";
                return "";
            case "firstName":
                return value.trim() === "" ? "First name is required" : "";
            case "lastName":
                return value.trim() === "" ? "Last name is required" : "";
        }
    }

    const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        const name = e.target.name as keyof RegisterUserRequest;
        const value = e.target.value;
        setForm(prev => ({...prev, [name]: value}));
        setErrors(prev => ({...prev, [name]: validateField(name, value)}));
    }

    const validate = () => {
        const newErrors: Errors = {};
        (Object.keys(form) as (keyof RegisterUserRequest)[]).forEach(key => {
            newErrors[key] = validateField(key, form[key]);
        });
        setErrors(newErrors);
        setSubmitError(undefined);
        if (Object.values(newErrors).every(err => !err)) {
            registerMutation.mutate(form);
        }
    }

    const inputClass = (name: keyof RegisterUserRequest) =>
        `border p-2 rounded-lg outline-none focus:ring-0 transition-colors ${
            errors[name]
                ? "border-red-500 focus:border-red-600"
                : "border-gray-300 focus:border-gray-500"
        }`;

    const renderField = (name: keyof RegisterUserRequest, label: string, type: string) => (
        <div className="flex flex-col gap-1 text-md font-light">
            <label htmlFor={`${name}Input`}>{label}:</label>
            <input
                type={type}
                name={name}
                id={`${name}Input`}
                value={form[name]}
                onChange={handleChange}
                className={inputClass(name)}
            />
            {errors[name] && <p className="text-xs font-extralight text-red-700">{errors[name]}</p>}
        </div>
    );

    return (
        <form
            onSubmit={(e) => {
                e.preventDefault();
                e.stopPropagation()
            }}
            className="flex flex-col gap-3"
        >
            {renderField("firstName", "First name", "text")}
            {renderField("lastName", "Last name", "text")}
            {renderField("email", "Email", "email")}
            {renderField("password", "Password", "password")}
            {submitError && <p className="text-xs font-extralight text-red-700">{submitError}</p>}
            <Button onClick={validate} className="w-fit bg-red-600 hover:bg-black transition duration-300" type="button" disabled={registerMutation.isPending}>
                {registerMutation.isPending ? "Registering..." : "Register"}
            </Button>
        </form>
    );
}

export default Register;

"use client"
import SearchBar from "@/components/search/search_bar";
import {UserIcon} from "lucide-react";
import Link from "next/link";
import {useSessionContext} from "@/contexts/session";

const Navbar = () => {
    const {user, logout} = useSessionContext();
    return(
        <header className="border-b bg-red-600">
            <div className="flex flex-col gap-3 pb-10">
                <div className="container mx-auto flex h-16 items-center justify-between px-4 text-white">
                    <Link href="/">
                        <h1 className="text-2xl tracking-tight font-semibold">TicketF</h1>
                    </Link>
                    {!user ?
                        <Link href="/auth/login" className="flex items-center gap-2 cursor-pointer">
                            <UserIcon/>
                            <h1 className="text-2xl tracking-tight font-semibold">Login</h1>
                        </Link>
                        :
                        <div onClick={logout} className="flex items-center gap-2 cursor-pointer">
                            <UserIcon/>
                            <h1 className="text-2xl tracking-tight font-semibold">Logout</h1>
                        </div>
                    }
                </div>
                <SearchBar />
            </div>
        </header>
    );
}

export default Navbar;
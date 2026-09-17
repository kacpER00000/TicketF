import SearchBar from "@/components/search/search_bar";


const Navbar = () => {
    return(
        <header className="border-b bg-red-600">
            <div className="flex flex-col gap-3 pb-10">
                <div className="container mx-auto flex h-16 items-center justify-between px-4 text-white">
                    <h1 className="text-2xl">TicketF</h1>
                    <h1 className="text-2xl">Log in</h1>
                </div>
                <SearchBar />
            </div>
        </header>
    );
}

export default Navbar;
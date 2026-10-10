"use client"
import {useEffect, useRef, useState} from "react"
import {DateRange} from "react-day-picker";
import {addDays} from "date-fns";
import {DatePickerWithRange} from "@/components/ui/range_picker";
import {Input} from "@/components/ui/input";
import { Search } from "lucide-react"
import {Button} from "@/components/ui/button";
import {SearchProposed} from "@/types/types";
import {SearchAPI} from "@/lib/search";
import ProposedSearchList from "@/components/search/proposed_search_list";
import {usePathname, useSearchParams} from "next/navigation";


const SearchBar = () => {
    const ref = useRef<HTMLDivElement>(null);
    const pathname = usePathname();
    const searchParams = useSearchParams();
    const [prevPathname, setPrevPathname] = useState(pathname+searchParams);
    const [showSearchProposed, setShowSearchProposed] = useState(false);
    const [date, setDate] = useState<DateRange | undefined>({
        from: new Date(),
        to: addDays(new Date(), 7)
    });
    const [query, setQuery] = useState<string>("");
    const [searchResult, setSearchResult] = useState<SearchProposed | null>(null);

    const reset = () => {
        setShowSearchProposed(false);
        setQuery("");
        setSearchResult(null);
    }

    if(prevPathname !== pathname+searchParams){
        setPrevPathname(pathname+searchParams);
        reset();
    }

    useEffect(() => {
        const handleOutSideClick = (event: MouseEvent) => {
            if (ref.current && !ref.current.contains(event.target as Node)) {
                reset();
            }
        };
        window.addEventListener("mousedown", handleOutSideClick);
        return () => {
            window.removeEventListener("mousedown", handleOutSideClick);
        };
    }, [ref]);

    useEffect(() => {
        if(query.trim() === ""){
            return;
        }
        const debounce = setTimeout(async () => {
            const result = await SearchAPI.searchProposed(query, date?.from, date?.to)
            setSearchResult(result);
            if(!showSearchProposed){
                setShowSearchProposed(true);
            }
        },500)
        return () => clearTimeout(debounce);
    }, [query,date, showSearchProposed]);

    const onDateChange = (date: DateRange | undefined) => {
        setDate(date)
    }

    return(
        <div ref={ref} className="relative container mx-auto flex flex-1 items-center justify-center gap-1">
            <DatePickerWithRange
                date={date}
                onDateChangeAction={onDateChange}
            />
            <div className="w-5/12 flex items-center gap-2 p-1 bg-white rounded-lg">
                <Search className="ml-2 text-muted-foreground" />

                <Input
                    className="flex-1 border-0 shadow-none focus-visible:ring-0 px-2.5"
                    placeholder="Search for artist, event or location"
                    value={query}
                    onChange={e => {
                        setQuery(e.target.value);
                        if(e.target.value === ""){
                            setSearchResult(null);
                        }
                    }}
                />

                <Button className="bg-red-600 hover:bg-red-700 transition-colors">
                    Search
                </Button>
            </div>
            <div className="absolute top-full left-0 right-0 z-50 mt-1.5">
                {searchResult && showSearchProposed && (
                    <ProposedSearchList
                        proposedSearch={searchResult}
                        query={query}
                        from={date?.from}
                        to={date?.to}
                    />
                )}
            </div>
        </div>
    );
}

export default SearchBar;
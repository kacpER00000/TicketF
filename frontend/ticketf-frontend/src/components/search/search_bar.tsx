"use client"
import { useState } from "react"
import {DateRange} from "react-day-picker";
import {addDays} from "date-fns";
import {DatePickerWithRange} from "@/components/ui/range_picker";
import {Input} from "@/components/ui/input";
import { Search } from "lucide-react"
import {Button} from "@/components/ui/button";


const SearchBar = () => {
    const [date, setDate] = useState<DateRange | undefined>({
        from: new Date(),
        to: addDays(new Date(), 7)
    });

    const onDateChange = (date: DateRange | undefined) => {
        setDate(date)
    }

    return(
        <div className="container mx-auto flex flex-1 items-center justify-center gap-1">
            <DatePickerWithRange
                date={date}
                onDateChangeAction={onDateChange}
            />
            <div className="w-5/12 flex items-center gap-2 p-1 bg-white rounded-lg">
                <Search className="ml-2 text-muted-foreground" />

                <Input
                    className="flex-1 border-0 shadow-none focus-visible:ring-0 px-2.5"
                    placeholder="Search for artist, event or location"
                />

                <Button className="bg-red-600 hover:bg-red-700 transition-colors">
                    Search
                </Button>
            </div>
        </div>
    );
}

export default SearchBar;
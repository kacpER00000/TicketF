import Card from "@/components/layout/card";
import {CityApi} from "@/lib/cities";
import {CitySummary} from "@/types/types";
import Link from "next/link";

const TrendingCitiesList = async () => {
    const cities = await CityApi.getTrendingCities()
    return(
        <article className="flex flex-1 flex-col gap-3 pb-3">
            <h1 className="text-white text-2xl font-semibold">Trending Cities</h1>
            <div className="flex flex-1 gap-3 overflow-x-auto">
                {cities.map((city: CitySummary) => (
                    <Link key={city.cityId} href={'/cities/' + city.cityId} className="flex flex-col h-full w-full">
                        <Card
                            key={city.cityId}
                            id={city.cityId}
                            name={city.cityName}
                            imgUrl={city.imgUrl}
                        />
                    </Link>
                ))}
            </div>
        </article>
    );
}

export default TrendingCitiesList;
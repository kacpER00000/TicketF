import Card from "@/components/layout/card";
import {CityApi} from "@/lib/cities";
import {City} from "@/types/types";

const TrendingCitiesList = async () => {
    const cities = await CityApi.getTrendingCities()
    return(
        <article className="flex flex-1 flex-col gap-3 pb-3">
            <h1 className="text-white text-2xl font-semibold">Trending Cities</h1>
            <div className="flex flex-1 gap-3 overflow-x-auto">
                {cities.map((city: City) => (
                    <Card
                        key={city.cityId}
                        id={city.cityId}
                        name={city.cityName}
                        imgUrl={null}
                    />
                ))}
            </div>
        </article>
    );
}

export default TrendingCitiesList;
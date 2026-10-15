import {Suspense} from "react";
import CityPage from "@/components/cities/city_page";

const Page = ({params}: PageProps<'/cities/[cityId]'>) => {
    return(
        <section className="flex flex-col flex-1 font-sans bg-black">
            <Suspense fallback={<div>Loading...</div>}>
                {
                    params.then(
                        ({cityId}) => <CityPage cityId={cityId}/>
                    )
                }
            </Suspense>
        </section>
    )
}

export default Page;
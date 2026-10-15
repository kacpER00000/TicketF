import {Suspense} from "react";
import LocationPage from "@/components/locations/location_page";

const Page = ({params}: PageProps<'/locations/[locationId]'>) => {
    return(
        <section className="flex flex-col flex-1 font-sans bg-black">
            <Suspense fallback={<div>Loading...</div>}>
                {
                    params.then(
                        ({locationId}) => <LocationPage locationId={locationId}/>
                    )
                }
            </Suspense>
        </section>
    );
}

export default Page;
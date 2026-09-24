import ArtistPage from "@/components/artists/artist_page";
import {Suspense} from "react";


const Page = ({params}: PageProps<'/artists/[artistId]'>) => {
    return(
        <section className="flex flex-col flex-1 px-20 py-15 font-sans bg-black">
            <Suspense fallback={<div>Loading...</div>}>
                {
                    params.then(
                        ({ artistId }) => <ArtistPage artistId={artistId} />
                    )
                }
            </Suspense>
        </section>
    )
}

export default Page;
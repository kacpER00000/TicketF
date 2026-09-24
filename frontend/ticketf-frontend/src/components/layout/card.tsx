import {EventItem} from "@/types/types";
import Image from "next/image";

type CardProps = {
    id: number,
    imgUrl: string | null,
    name: string,
}

const Card = ({id,imgUrl,name}: CardProps) => {
    return(
        <div className="w-full max-w-lg max-h-full rounded-lg bg-card shadow-sm border hover:bg-red-300 transition duration-200 cursor-pointer overflow-hidden">
            {imgUrl &&
                <div className="relative w-full aspect-video">
                    <Image
                        src={imgUrl}
                        alt={name}
                        fill
                        sizes="(max-width: 768px) 100vw, (max-width: 1200px) 50vw, 33vw"
                        className="absolute object-cover"
                    />
                </div>
            }
            <h3 className="p-3 text-lg font-semibold tracking-tight">{name}</h3>
        </div>
    );
}
export default Card;
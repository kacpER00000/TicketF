
type SearchLoadingProps = {
    shape: 'rect' | 'circle'
}

const SearchLoading = ({shape}: SearchLoadingProps) => {
    return (
        <div className="w-full max-w-sm">
            <div className="flex animate-pulse space-x-4 flex-1 gap-3 p-3 items-center rounded-2xl">
                {shape === 'rect' ?
                    <div className="h-26 w-52 rounded-md bg-gray-200"></div>
                    :
                    <div className="h-14 w-14 rounded bg-gray-200"></div>
                }
                <div className="flex-1 space-y-6 py-1">
                    <div className="grid grid-cols-3 gap-4">
                        <div className="col-span-2 h-2 rounded bg-gray-200"></div>
                        <div className="col-span-1 h-2 rounded bg-gray-200"></div>
                    </div>
                    <div className="h-2 rounded bg-gray-200"></div>
                    <div className="space-y-3">

                        <div className="h-2 rounded bg-gray-200"></div>
                    </div>
                </div>
            </div>
        </div>
    );
}
export default SearchLoading;
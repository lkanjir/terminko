import errorImg from "../../assets/images/couldntLoad.png";
import { ReloadIcon, UserSupportIcon } from "../icons";
const CouldntLoad = ({ text = "data" }) => {
  return (
    <div className="grid h-full place-items-center px-6">
      <div className="grid max-w-4xl justify-items-center gap-5 text-center">
        <img src={errorImg} alt="Error image" className="h-[40vh] select-none" />

        <h2 className="text-center text-5xl font-bold">Oops! Something went wrong while loading the {text}</h2>

        <p className="text-center text-md font-medium text-gray-600">
          We are currently unable to access the requested information. Please check your internet connection and try again in a few moments.
        </p>

        <div className="flex flex-col items-center justify-center gap-4 sm:flex-row">
          <button
            className="cursor-pointer inline-flex items-center justify-center gap-2 rounded-full bg-neutral-600 px-7 py-3 text-sm font-semibold text-white shadow-md transition hover:bg-neutral-700 active:scale-95"
            onClick={() => window.location.reload()}
          >
            <ReloadIcon size={24} color="#e0e7ff" />
            Try again
          </button>

          <button className="cursor-pointer inline-flex items-center justify-center gap-2 rounded-full border border-neutral-300 bg-white px-7 py-3 text-sm font-medium text-neutral-700 transition hover:bg-neutral-50 active:scale-95">
            <UserSupportIcon size={24} color="#525252" />
            Contact support
          </button>
        </div>
      </div>
    </div>
  );
};

export default CouldntLoad;

#include "icc_mux.hpp"

#include <webp/demux.h>
#include <webp/mux.h>

namespace compress::webp {

std::vector<uint8_t> IccMux::mux(
    const uint8_t* image,
    size_t image_size,
    const uint8_t* icc,
    size_t icc_size,
    std::string& error_message) const {
    error_message.clear();
    WebPMux* mux = WebPMuxNew();
    if (mux == nullptr) {
        error_message = "WebPMuxNew failed";
        return {};
    }

    WebPData image_data;
    image_data.bytes = image;
    image_data.size = image_size;
    if (WebPMuxSetImage(mux, &image_data, 1) != WEBP_MUX_OK) {
        WebPMuxDelete(mux);
        error_message = "WebPMuxSetImage failed";
        return {};
    }

    WebPData icc_data;
    icc_data.bytes = icc;
    icc_data.size = icc_size;
    if (WebPMuxSetChunk(mux, "ICCP", &icc_data, 1) != WEBP_MUX_OK) {
        WebPMuxDelete(mux);
        error_message = "WebPMuxSetChunk(ICCP) failed";
        return {};
    }

    WebPData output;
    WebPDataInit(&output);
    if (WebPMuxAssemble(mux, &output) != WEBP_MUX_OK) {
        WebPMuxDelete(mux);
        error_message = "WebPMuxAssemble failed";
        return {};
    }
    WebPMuxDelete(mux);

    std::vector<uint8_t> result(output.bytes, output.bytes + output.size);
    WebPDataClear(&output);
    return result;
}

std::vector<uint8_t> IccMux::extract(const uint8_t* webp, size_t size) const {
    if (webp == nullptr || size == 0) {
        return {};
    }

    WebPData data;
    data.bytes = webp;
    data.size = size;

    WebPDemuxer* demux = WebPDemux(&data);
    if (demux == nullptr) {
        return {};
    }

    WebPChunkIterator iter;
    std::vector<uint8_t> result;
    if (WebPDemuxGetChunk(demux, "ICCP", 1, &iter)) {
        result.assign(iter.chunk.bytes, iter.chunk.bytes + iter.chunk.size);
        WebPDemuxReleaseChunkIterator(&iter);
    }
    WebPDemuxDelete(demux);
    return result;
}

} // namespace compress::webp

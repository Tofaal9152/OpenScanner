// score <dir> <page>...
// For each page: <dir>/<page>.jpg is the photo and <dir>/<page>_<id>.png CamScanner's screenshot per filter.
// Finds where CamScanner cropped the photo, applies our filters to that same crop and prints the mean absolute
// difference (0-255) per filter, plus the overlap (IoU) of our detected page with CamScanner's.
#include "scan_core.h"

#include <algorithm>
#include <cmath>
#include <cstdio>
#include <string>
#include <vector>

#include <opencv2/calib3d.hpp>
#include <opencv2/features2d.hpp>
#include <opencv2/imgcodecs.hpp>
#include <opencv2/imgproc.hpp>

using openscanner::Filter;

struct Mode { int id; Filter filter; const char* name; };
const Mode kModes[] = {{-1, Filter::Original, "original"}, {15, Filter::Lighten, "lighten"}, {17, Filter::Magic, "enhance"},
                       {-10, Filter::NoShadow, "noshadow"}, {19, Filter::BlackWhite, "bw"}, {16, Filter::Eco, "eco"},
                       {10, Filter::Grayscale, "gray"}, {110, Filter::Invert, "invert"},
                       {1000, Filter::MagicPro, "magicpro"},
                       {1001, Filter::NoWatermark, "nomark"}, {1002, Filter::NoHandwriting, "nohand"}};

// The page inside a screenshot: everything that differs from the flat app background around it.
cv::Rect pageBox(const cv::Mat& a, const cv::Mat& b) {
    const cv::Scalar bg(a.at<cv::Vec3b>(5, 5));
    cv::Mat ma, mb;
    cv::inRange(a, bg - cv::Scalar::all(4), bg + cv::Scalar::all(4), ma);
    cv::inRange(b, bg - cv::Scalar::all(4), bg + cv::Scalar::all(4), mb);
    const cv::Mat on = ~(ma & mb);
    const auto span = [&](int dim) {
        cv::Mat s;
        cv::reduce(on, s, dim, cv::REDUCE_AVG, CV_32F);
        int lo = 0, hi = static_cast<int>(s.total()) - 1;
        while (lo < hi && s.at<float>(lo) < 30) ++lo;
        while (hi > lo && s.at<float>(hi) < 30) --hi;
        return cv::Range(lo, hi + 1);
    };
    const cv::Range x = span(0), y = span(1);
    return {x.start, y.start, x.size(), y.size()};
}

int main(int argc, char** argv) {
    const std::string dir = std::string(argv[1]) + "/";
    std::vector<double> total(std::size(kModes));
    double totalIou = 0;
    int pages = 0;
    printf("%-8s %5s", "page", "iou");
    for (const auto& m : kModes) printf(" %8s", m.name);
    printf("\n");
    for (int a = 2; a < argc; ++a) {
        const std::string page = argv[a];
        const auto shot = [&](int id) { return cv::imread(dir + page + "_" + std::to_string(id) + ".png"); };
        const cv::Mat photo = cv::imread(dir + page + ".jpg"), original = shot(-1), bw = shot(19);
        if (photo.empty() || original.empty() || bw.empty()) { printf("%-8s missing files\n", page.c_str()); continue; }
        const cv::Rect box = pageBox(original, bw);

        cv::Mat ga, gb;
        cv::cvtColor(photo, ga, cv::COLOR_BGR2GRAY);
        cv::cvtColor(original(box), gb, cv::COLOR_BGR2GRAY);
        const double s = std::min(1.0, 1600.0 / std::max(ga.cols, ga.rows));
        cv::resize(ga, ga, {}, s, s, cv::INTER_AREA);
        const auto orb = cv::ORB::create(8000);
        std::vector<cv::KeyPoint> ka, kb;
        cv::Mat da, db;
        orb->detectAndCompute(ga, cv::noArray(), ka, da);
        orb->detectAndCompute(gb, cv::noArray(), kb, db);
        std::vector<std::vector<cv::DMatch>> pairs;
        if (!da.empty() && !db.empty()) cv::BFMatcher(cv::NORM_HAMMING).knnMatch(db, da, pairs, 2);
        std::vector<cv::Point2f> from, to;
        for (const auto& p : pairs) {
            if (p.size() < 2 || p[0].distance > 0.75f * p[1].distance) continue;
            from.push_back(kb[p[0].queryIdx].pt);
            to.push_back(ka[p[0].trainIdx].pt * (1 / s));
        }
        cv::Mat inliers;
        const cv::Mat h = from.size() < 12 ? cv::Mat() : cv::findHomography(from, to, cv::RANSAC, 3, inliers);
        // Pages without text, or made of one repeated shape, cannot be placed reliably.
        if (h.empty() || cv::countNonZero(inliers) < 60) { printf("%-8s could not be aligned\n", page.c_str()); continue; }

        const float w = static_cast<float>(box.width), t = static_cast<float>(box.height);
        const float px = static_cast<float>(photo.cols), py = static_cast<float>(photo.rows);
        std::vector<cv::Point2f> theirs, ours, common;
        cv::perspectiveTransform(std::vector<cv::Point2f>{{0, 0}, {w, 0}, {w, t}, {0, t}}, theirs, h);
        for (const auto& p : openscanner::detectPage(photo).quad) ours.emplace_back(p.x * px, p.y * py);
        const double inter = cv::intersectConvexConvex(theirs, ours, common);
        const double iou = inter / (cv::contourArea(theirs) + cv::contourArea(ours) - inter);

        // Filters run at twice the size of the screenshot, as the app works on more pixels than it shows.
        const cv::Mat half = (cv::Mat_<double>(3, 3) << 0.5, 0, 0, 0, 0.5, 0, 0, 0, 1);
        cv::Mat flat;
        cv::warpPerspective(photo, flat, h * half, box.size() * 2, cv::INTER_CUBIC | cv::WARP_INVERSE_MAP, cv::BORDER_REPLICATE);
        printf("%-8s %5.3f", page.c_str(), iou);
        for (size_t i = 0; i < std::size(kModes); ++i) {
            const cv::Mat reference = shot(kModes[i].id);
            if (reference.empty()) { printf(" %8s", "nan"); continue; }  // not every filter is captured for every page
            cv::Mat out = openscanner::applyFilter(flat, kModes[i].filter), diff;
            if (out.channels() == 1) cv::cvtColor(out, out, cv::COLOR_GRAY2BGR);
            cv::resize(out, out, box.size(), 0, 0, cv::INTER_AREA);
            cv::imwrite(dir + "ours_" + page + "_" + std::to_string(kModes[i].id) + ".png", out);
            cv::absdiff(out, reference(box), diff);
            diff(cv::Rect(0, 0, std::min(130, box.width), std::min(130, box.height))).setTo(0);  // delete button
            const cv::Scalar m = cv::mean(diff);
            const double e = (m[0] + m[1] + m[2]) / 3;
            total[i] += e;
            printf(" %8.1f", e);
        }
        printf("\n");
        totalIou += iou;
        ++pages;
    }
    if (pages == 0) return 1;
    printf("%-8s %5.3f", "MEAN", totalIou / pages);
    for (const double v : total) printf(" %8.1f", v / pages);
    printf("\n");
}
